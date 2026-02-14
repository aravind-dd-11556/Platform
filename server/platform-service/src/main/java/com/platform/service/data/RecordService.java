package com.platform.service.data;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.meta.FilterCondition;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.DataEntityAudit;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaValidationRule;
import com.platform.model.enums.FilterOperator;
import com.platform.dbfirewall.cache.CacheEvictionService;
import com.platform.model.enums.EventType;
import com.platform.repository.data.DataEntityAuditRepository;
import com.platform.repository.data.DataEntityRepository;
import com.platform.service.event.EventPublisherService;
import com.platform.service.meta.MetaEntityDefinitionService;
import com.platform.service.meta.MetaFieldDefinitionService;
import com.platform.service.meta.MetaValidationRuleService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.platform.security.SecurityUtils;
import com.platform.service.acl.RecordSecurityService;
import com.platform.service.acl.RecordSecurityService.RecordAccessScope;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class RecordService {

    private final DataEntityRepository dataEntityRepository;
    private final DataEntityAuditRepository auditRepository;
    private final MetaEntityDefinitionService entityDefinitionService;
    private final MetaFieldDefinitionService fieldDefinitionService;
    private final MetaValidationRuleService validationRuleService;
    private final DynamicFieldMapper fieldMapper;
    private final RecordValidationService validationService;
    private final LookupResolverService lookupResolverService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final RollupEvaluatorService rollupEvaluatorService;
    private final SearchIndexService searchIndexService;
    private final RecordSecurityService securityService;
    private final CacheEvictionService cacheEvictionService;
    private final EventPublisherService eventPublisher;
    private final com.platform.service.webhook.WebhookService webhookService;

    private static final Set<String> COMPUTED_TYPES = Set.of("FORMULA", "ROLLUP_SUMMARY", "MIRROR", "AUTO_NUMBER");

    public Map<String, Object> create(Long entityId, Map<String, Object> fields) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        // Security: check entity-level CREATE permission
        securityService.checkEntityAccess(tenantId, entityId, userId, roleIds, "CREATE");

        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);
        List<MetaValidationRule> rules = loadValidationRules(entityId, tenantId);

        if (fields == null || fields.isEmpty()) {
            throw new ValidationException("Request body must contain at least one field");
        }

        // Strip computed fields from input (they are read-only)
        Map<String, Object> writableFields = stripComputedFields(fields, fieldDefs);

        // Security: strip fields user can't write
        Set<String> allowedWriteFields = securityService.getWritableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        writableFields = filterByAllowedFields(writableFields, allowedWriteFields);

        validationService.validateCreate(writableFields, fieldDefs, rules);

        // Validate lookup references
        lookupResolverService.validateLookupValues(writableFields, fieldDefs, tenantId);

        DataEntity entity = new DataEntity();
        entity.setTenantId(tenantId);
        entity.setEntityId(entityId);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setCreatedBy(userId);

        fieldMapper.mapToEntity(writableFields, fieldDefs, entity);

        // Generate AUTO_NUMBER values
        generateAutoNumbers(tenantId, entityId, fieldDefs, entity);

        DataEntity saved = dataEntityRepository.save(entity);
        log.info("Created record: id={}, entityId={}", saved.getId(), entityId);

        createAuditEntry(tenantId, entityId, saved.getId(), "CREATE", null, null, null);
        searchIndexService.indexRecord(tenantId, entityId, saved.getId(), fieldDefs, saved);
        cacheEvictionService.evictRecordCachesForEntity(tenantId, entityId);
        Map<String, Object> createPayload = new LinkedHashMap<>(Map.of(
                "entityId", entityId, "recordId", saved.getId()));
        if (TenantContext.isSystemExecution()) {
            createPayload.put("triggeredByRule", true);
        }
        eventPublisher.publishRecordEvent(EventType.RECORD_CREATED, tenantId, userId,
                entityId, saved.getId(), createPayload);

        // Trigger webhooks for record.created event
        Map<String, Object> webhookPayload = new LinkedHashMap<>(Map.of(
            "event", "record.created",
            "entity_id", entityId,
            "record_id", saved.getId(),
            "data", fieldMapper.mapToResponse(saved, fieldDefs),
            "timestamp", java.time.Instant.now().toString()
        ));
        webhookService.triggerWebhooks("record.created", entityId, webhookPayload);

        Map<String, Object> response = fieldMapper.mapToResponse(saved, fieldDefs);
        enrichResponse(List.of(response), fieldDefs, tenantId, saved.getId(), true);

        // Security: filter response to readable fields only
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        filterResponseFields(response, readableFields);
        return response;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> findAll(Long entityId, int page, int size,
                                              String sortBy, String sortDir, String filter) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);

        String physicalSort = fieldMapper.translateSortField(sortBy, fieldDefs);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // Security: determine record access scope
        RecordAccessScope scope = securityService.getRecordAccessScope(tenantId, entityId, userId, roleIds);
        if (scope.type() == RecordAccessScope.ScopeType.NONE) {
            return Page.empty(pageable);
        }

        Page<DataEntity> result;

        if (filter != null && !filter.isEmpty()) {
            Specification<DataEntity> spec = buildFilterSpecification(tenantId, entityId, filter, fieldDefs);
            if (scope.type() == RecordAccessScope.ScopeType.FILTERED) {
                spec = spec.and(buildSecuritySpec(tenantId, entityId, userId, scope));
            }
            result = dataEntityRepository.findAll(spec, pageable);
        } else {
            if (scope.type() == RecordAccessScope.ScopeType.FILTERED) {
                Specification<DataEntity> spec = buildBaseSpec(tenantId, entityId)
                        .and(buildSecuritySpec(tenantId, entityId, userId, scope));
                result = dataEntityRepository.findAll(spec, pageable);
            } else {
                result = dataEntityRepository.findByTenantIdAndEntityIdAndStatusNot(
                        tenantId, entityId, StatusConstants.DELETED, pageable);
            }
        }

        Page<Map<String, Object>> mappedResult = result.map(entity -> fieldMapper.mapToResponse(entity, fieldDefs));

        // Batch enrich: lookups + formulas (skip rollup/mirror in list views)
        List<Map<String, Object>> records = new ArrayList<>(mappedResult.getContent());
        lookupResolverService.resolveLookups(records, fieldDefs, tenantId);
        computeFormulas(records, fieldDefs);

        // Security: filter response fields
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        records.forEach(r -> filterResponseFields(r, readableFields));

        return mappedResult;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> findAllByIds(Long entityId, List<Long> recordIds,
                                                    int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);
        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);

        String physicalSort = fieldMapper.translateSortField(sortBy, fieldDefs);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // Security: determine access scope
        RecordAccessScope scope = securityService.getRecordAccessScope(tenantId, entityId, userId, roleIds);
        if (scope.type() == RecordAccessScope.ScopeType.NONE) {
            return Page.empty(pageable);
        }

        Specification<DataEntity> spec = (root, query, cb) -> cb.and(
                cb.equal(root.get("tenantId"), tenantId),
                cb.equal(root.get("entityId"), entityId),
                cb.notEqual(root.get("status"), StatusConstants.DELETED),
                root.get("id").in(recordIds)
        );

        if (scope.type() == RecordAccessScope.ScopeType.FILTERED) {
            spec = spec.and(buildSecuritySpec(tenantId, entityId, userId, scope));
        }

        Page<DataEntity> result = dataEntityRepository.findAll(spec, pageable);
        Page<Map<String, Object>> mappedResult = result.map(entity -> fieldMapper.mapToResponse(entity, fieldDefs));

        List<Map<String, Object>> records = new ArrayList<>(mappedResult.getContent());
        lookupResolverService.resolveLookups(records, fieldDefs, tenantId);
        computeFormulas(records, fieldDefs);

        // Security: filter response fields
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        records.forEach(r -> filterResponseFields(r, readableFields));

        return mappedResult;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> findById(Long entityId, Long recordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        DataEntity entity = dataEntityRepository
                .findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Record", recordId));

        // Security: check record-level READ access
        securityService.checkRecordAccess(tenantId, entityId, recordId, userId, roleIds, "READ", entity.getCreatedBy());

        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);
        Map<String, Object> response = fieldMapper.mapToResponse(entity, fieldDefs);

        // Full enrichment for single-record view (includes rollup + mirror)
        enrichResponse(List.of(response), fieldDefs, tenantId, recordId, true);

        // Security: filter response fields
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        filterResponseFields(response, readableFields);
        return response;
    }

    public Map<String, Object> update(Long entityId, Long recordId, Map<String, Object> fields) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        DataEntity entity = dataEntityRepository
                .findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Record", recordId));

        // Security: check record-level UPDATE access
        securityService.checkRecordAccess(tenantId, entityId, recordId, userId, roleIds, "UPDATE", entity.getCreatedBy());

        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);
        List<MetaValidationRule> rules = loadValidationRules(entityId, tenantId);

        if (fields == null || fields.isEmpty()) {
            throw new ValidationException("Request body must contain at least one field");
        }

        // Strip computed fields from input
        Map<String, Object> writableFields = stripComputedFields(fields, fieldDefs);

        // Security: strip fields user can't write
        Set<String> allowedWriteFields = securityService.getWritableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        writableFields = filterByAllowedFields(writableFields, allowedWriteFields);

        validationService.validateUpdate(writableFields, fieldDefs, rules);

        // Validate lookup references
        lookupResolverService.validateLookupValues(writableFields, fieldDefs, tenantId);

        // Capture old values and create audit entries for changed fields
        Map<String, MetaFieldDefinition> fieldMap = new LinkedHashMap<>();
        for (MetaFieldDefinition fd : fieldDefs) {
            fieldMap.put(fd.getName(), fd);
        }

        List<String> changedFieldNames = new ArrayList<>();
        Map<String, String> oldValueMap = new LinkedHashMap<>();
        Map<String, String> newValueMap = new LinkedHashMap<>();

        for (Map.Entry<String, Object> entry : writableFields.entrySet()) {
            MetaFieldDefinition fd = fieldMap.get(entry.getKey());
            if (fd != null && fd.getColumnName() != null) {
                String oldValue = fieldMapper.readColumnValue(entity, fd.getColumnName());
                String newValue = entry.getValue() != null ? entry.getValue().toString() : null;
                if (!Objects.equals(oldValue, newValue)) {
                    createAuditEntry(tenantId, entityId, recordId, "UPDATE",
                            entry.getKey(), oldValue, newValue);
                    changedFieldNames.add(entry.getKey());
                    oldValueMap.put(entry.getKey(), oldValue);
                    newValueMap.put(entry.getKey(), newValue);
                }
            }
        }

        fieldMapper.mapToEntity(writableFields, fieldDefs, entity);
        entity.setUpdatedBy(userId);

        DataEntity saved = dataEntityRepository.save(entity);
        log.info("Updated record: id={}, entityId={}", saved.getId(), entityId);

        searchIndexService.indexRecord(tenantId, entityId, saved.getId(), fieldDefs, saved);
        cacheEvictionService.evictRecordCachesForEntity(tenantId, entityId);

        Map<String, Object> eventPayload = new LinkedHashMap<>();
        eventPayload.put("entityId", entityId);
        eventPayload.put("recordId", saved.getId());
        eventPayload.put("changedFields", changedFieldNames);
        eventPayload.put("oldValues", oldValueMap);
        eventPayload.put("newValues", newValueMap);
        if (TenantContext.isSystemExecution()) {
            eventPayload.put("triggeredByRule", true);
        }
        eventPublisher.publishRecordEvent(EventType.RECORD_UPDATED, tenantId, userId,
                entityId, saved.getId(), eventPayload);

        // Trigger webhooks for record.updated event
        Map<String, Object> webhookPayload = new LinkedHashMap<>(Map.of(
            "event", "record.updated",
            "entity_id", entityId,
            "record_id", saved.getId(),
            "changed_fields", changedFieldNames,
            "old_values", oldValueMap,
            "new_values", newValueMap,
            "data", fieldMapper.mapToResponse(saved, fieldDefs),
            "timestamp", java.time.Instant.now().toString()
        ));
        webhookService.triggerWebhooks("record.updated", entityId, webhookPayload);

        Map<String, Object> response = fieldMapper.mapToResponse(saved, fieldDefs);
        enrichResponse(List.of(response), fieldDefs, tenantId, recordId, true);

        // Security: filter response fields
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        filterResponseFields(response, readableFields);
        return response;
    }

    public void delete(Long entityId, Long recordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        DataEntity entity = dataEntityRepository
                .findByIdAndTenantIdAndEntityIdAndStatusNot(recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Record", recordId));

        // Security: check record-level DELETE access
        securityService.checkRecordAccess(tenantId, entityId, recordId, userId, roleIds, "DELETE", entity.getCreatedBy());

        entity.setStatus(StatusConstants.DELETED);
        dataEntityRepository.save(entity);
        log.info("Soft-deleted record: id={}, entityId={}", recordId, entityId);

        createAuditEntry(tenantId, entityId, recordId, "DELETE", null, null, null);
        searchIndexService.removeIndex(tenantId, entityId, recordId);
        cacheEvictionService.evictRecordCachesForEntity(tenantId, entityId);
        Map<String, Object> deletePayload = new LinkedHashMap<>(Map.of(
                "entityId", entityId, "recordId", recordId));
        if (TenantContext.isSystemExecution()) {
            deletePayload.put("triggeredByRule", true);
        }
        eventPublisher.publishRecordEvent(EventType.RECORD_DELETED, tenantId, userId,
                entityId, recordId, deletePayload);

        // Trigger webhooks for record.deleted event
        Map<String, Object> webhookPayload = new LinkedHashMap<>(Map.of(
            "event", "record.deleted",
            "entity_id", entityId,
            "record_id", recordId,
            "timestamp", java.time.Instant.now().toString()
        ));
        webhookService.triggerWebhooks("record.deleted", entityId, webhookPayload);
    }

    // --- Phase 5: Response enrichment ---

    private void enrichResponse(List<Map<String, Object>> records, List<MetaFieldDefinition> fieldDefs,
                                 Long tenantId, Long recordId, boolean includeExpensive) {
        // Resolve lookups (batch)
        lookupResolverService.resolveLookups(records, fieldDefs, tenantId);

        // Compute formulas
        computeFormulas(records, fieldDefs);

        // Rollup + Mirror only for single-record views
        if (includeExpensive && records.size() == 1) {
            Map<String, Object> record = records.get(0);
            for (MetaFieldDefinition fd : fieldDefs) {
                if ("ROLLUP_SUMMARY".equals(fd.getFieldType())) {
                    Object value = rollupEvaluatorService.evaluate(fd, recordId, tenantId);
                    if (value != null) {
                        record.put(fd.getName(), value);
                    }
                } else if ("MIRROR".equals(fd.getFieldType())) {
                    Object value = lookupResolverService.resolveMirror(fd, record, fieldDefs, tenantId);
                    if (value != null) {
                        record.put(fd.getName(), value);
                    }
                }
            }
        }
    }

    private void computeFormulas(List<Map<String, Object>> records, List<MetaFieldDefinition> fieldDefs) {
        List<MetaFieldDefinition> formulaFields = fieldDefs.stream()
                .filter(fd -> "FORMULA".equals(fd.getFieldType()) && fd.getFormulaExpression() != null)
                .toList();

        if (formulaFields.isEmpty()) return;

        for (Map<String, Object> record : records) {
            for (MetaFieldDefinition fd : formulaFields) {
                Object value = formulaEvaluatorService.evaluate(fd.getFormulaExpression(), record);
                if (value != null) {
                    record.put(fd.getName(), value);
                }
            }
        }
    }

    private void generateAutoNumbers(Long tenantId, Long entityId, List<MetaFieldDefinition> fieldDefs, DataEntity entity) {
        for (MetaFieldDefinition fd : fieldDefs) {
            if (!"AUTO_NUMBER".equals(fd.getFieldType()) || fd.getColumnName() == null) continue;

            String prefix = fd.getAutoNumberPrefix() != null ? fd.getAutoNumberPrefix() : "";
            Long startValue = fd.getAutoNumberStartValue() != null ? fd.getAutoNumberStartValue() : 1L;

            long count = dataEntityRepository.countByTenantIdAndEntityIdAndStatusNot(
                    tenantId, entityId, StatusConstants.DELETED);
            long nextValue = startValue + count;

            String formatted;
            String format = fd.getAutoNumberFormat();
            if (format != null && format.startsWith("%")) {
                // Java printf-style format, e.g. %05d
                formatted = prefix + String.format(format, nextValue);
            } else if (format != null && format.contains("{")) {
                int padding = (int) format.chars().filter(c -> c == '0').count();
                if (padding > 0) {
                    formatted = prefix + String.format("%0" + padding + "d", nextValue);
                } else {
                    formatted = prefix + nextValue;
                }
            } else {
                formatted = prefix + nextValue;
            }

            org.springframework.beans.BeanWrapper wrapper = new org.springframework.beans.BeanWrapperImpl(entity);
            wrapper.setPropertyValue(fd.getColumnName(), formatted);
        }
    }

    private Map<String, Object> stripComputedFields(Map<String, Object> fields, List<MetaFieldDefinition> fieldDefs) {
        Map<String, Object> result = new LinkedHashMap<>(fields);
        for (MetaFieldDefinition fd : fieldDefs) {
            if (COMPUTED_TYPES.contains(fd.getFieldType())) {
                result.remove(fd.getName());
            }
        }
        return result;
    }

    // --- Security helpers ---

    private Map<String, Object> filterByAllowedFields(Map<String, Object> fields, Set<String> allowedFields) {
        Map<String, Object> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            if (allowedFields.contains(entry.getKey())) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        return filtered;
    }

    private void filterResponseFields(Map<String, Object> response, Set<String> readableFields) {
        response.keySet().removeIf(key ->
                !readableFields.contains(key) && !"id".equals(key) && !"createdAt".equals(key)
                        && !"updatedAt".equals(key) && !"status".equals(key)
                        && !"createdBy".equals(key) && !"updatedBy".equals(key));
    }

    private Specification<DataEntity> buildBaseSpec(Long tenantId, Long entityId) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("tenantId"), tenantId),
                cb.equal(root.get("entityId"), entityId),
                cb.notEqual(root.get("status"), StatusConstants.DELETED)
        );
    }

    private Specification<DataEntity> buildSecuritySpec(Long tenantId, Long entityId,
                                                         Long userId, RecordAccessScope scope) {
        return (root, query, cb) -> {
            // Owner OR explicitly granted record IDs
            Predicate ownerPredicate = cb.equal(root.get("createdBy"), userId);
            if (scope.grantedRecordIds() != null && !scope.grantedRecordIds().isEmpty()) {
                Predicate grantedPredicate = root.get("id").in(scope.grantedRecordIds());
                return cb.or(ownerPredicate, grantedPredicate);
            }
            return ownerPredicate;
        };
    }

    // --- Existing helpers ---

    private void validateEntityExists(Long entityId, Long tenantId) {
        entityDefinitionService.findById(entityId); // cached via @Cacheable
    }

    private List<MetaFieldDefinition> loadFieldDefinitions(Long entityId, Long tenantId) {
        return fieldDefinitionService.getCachedFieldDefinitions(entityId);
    }

    private List<MetaValidationRule> loadValidationRules(Long entityId, Long tenantId) {
        return validationRuleService.getCachedValidationRules(entityId);
    }

    private void createAuditEntry(Long tenantId, Long entityId, Long recordId,
                                   String action, String fieldName, String oldValue, String newValue) {
        DataEntityAudit audit = new DataEntityAudit();
        audit.setTenantId(tenantId);
        audit.setEntityId(entityId);
        audit.setRecordId(recordId);
        audit.setAction(action);
        audit.setFieldName(fieldName);
        audit.setOldValue(oldValue);
        audit.setNewValue(newValue);
        auditRepository.save(audit);
    }

    // --- Phase 6: Advanced filter with view support ---

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> findAllWithFilter(Long entityId, int page, int size,
                                                        String sortBy, String sortDir,
                                                        FilterConfig filterConfig) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        validateEntityExists(entityId, tenantId);

        List<MetaFieldDefinition> fieldDefs = loadFieldDefinitions(entityId, tenantId);

        String physicalSort = fieldMapper.translateSortField(sortBy, fieldDefs);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        // Security: determine record access scope
        RecordAccessScope scope = securityService.getRecordAccessScope(tenantId, entityId, userId, roleIds);
        if (scope.type() == RecordAccessScope.ScopeType.NONE) {
            return Page.empty(pageable);
        }

        Page<DataEntity> result;

        if (filterConfig != null && filterConfig.getConditions() != null && !filterConfig.getConditions().isEmpty()) {
            Specification<DataEntity> spec = buildAdvancedFilterSpecification(tenantId, entityId, filterConfig, fieldDefs);
            if (scope.type() == RecordAccessScope.ScopeType.FILTERED) {
                spec = spec.and(buildSecuritySpec(tenantId, entityId, userId, scope));
            }
            result = dataEntityRepository.findAll(spec, pageable);
        } else {
            if (scope.type() == RecordAccessScope.ScopeType.FILTERED) {
                Specification<DataEntity> spec = buildBaseSpec(tenantId, entityId)
                        .and(buildSecuritySpec(tenantId, entityId, userId, scope));
                result = dataEntityRepository.findAll(spec, pageable);
            } else {
                result = dataEntityRepository.findByTenantIdAndEntityIdAndStatusNot(
                        tenantId, entityId, StatusConstants.DELETED, pageable);
            }
        }

        Page<Map<String, Object>> mappedResult = result.map(entity -> fieldMapper.mapToResponse(entity, fieldDefs));

        List<Map<String, Object>> records = new ArrayList<>(mappedResult.getContent());
        lookupResolverService.resolveLookups(records, fieldDefs, tenantId);
        computeFormulas(records, fieldDefs);

        // Security: filter response fields
        Set<String> readableFields = securityService.getReadableFieldNames(tenantId, entityId, roleIds, fieldDefs);
        records.forEach(r -> filterResponseFields(r, readableFields));

        return mappedResult;
    }

    private Specification<DataEntity> buildAdvancedFilterSpecification(Long tenantId, Long entityId,
                                                                        FilterConfig filterConfig,
                                                                        List<MetaFieldDefinition> fieldDefs) {
        return (root, query, cb) -> {
            // Base predicates: tenant + entity + not deleted
            Predicate basePredicate = cb.and(
                    cb.equal(root.get("tenantId"), tenantId),
                    cb.equal(root.get("entityId"), entityId),
                    cb.notEqual(root.get("status"), StatusConstants.DELETED)
            );

            List<FilterCondition> conditions = filterConfig.getConditions();
            if (conditions == null || conditions.isEmpty()) {
                return basePredicate;
            }

            List<Predicate> filterPredicates = new ArrayList<>();
            for (FilterCondition condition : conditions) {
                String col = fieldMapper.translateFilterField(condition.getField(), fieldDefs);
                if (col == null) {
                    throw new ValidationException("Unknown filter field: " + condition.getField());
                }

                FilterOperator op;
                try {
                    op = FilterOperator.valueOf(condition.getOp());
                } catch (IllegalArgumentException e) {
                    throw new ValidationException("Unknown filter operator: " + condition.getOp());
                }

                boolean isBigint = col.startsWith("bigint");
                Predicate predicate = buildOperatorPredicate(root, cb, col, op, condition.getValue(), isBigint, condition.getField());
                filterPredicates.add(predicate);
            }

            Predicate combinedFilter;
            if ("OR".equalsIgnoreCase(filterConfig.getLogic())) {
                combinedFilter = cb.or(filterPredicates.toArray(new Predicate[0]));
            } else {
                combinedFilter = cb.and(filterPredicates.toArray(new Predicate[0]));
            }

            return cb.and(basePredicate, combinedFilter);
        };
    }

    @SuppressWarnings("unchecked")
    private Predicate buildOperatorPredicate(jakarta.persistence.criteria.Root<DataEntity> root,
                                              jakarta.persistence.criteria.CriteriaBuilder cb,
                                              String col, FilterOperator op, String value,
                                              boolean isBigint, String fieldName) {
        return switch (op) {
            case EQUALS -> {
                if (isBigint) {
                    yield cb.equal(root.get(col), parseLong(value, fieldName));
                }
                yield cb.equal(root.get(col), value);
            }
            case NOT_EQUALS -> {
                if (isBigint) {
                    yield cb.notEqual(root.get(col), parseLong(value, fieldName));
                }
                yield cb.notEqual(root.get(col), value);
            }
            case GREATER_THAN -> cb.greaterThan(root.get(col), parseLong(value, fieldName));
            case GREATER_THAN_OR_EQUAL -> cb.greaterThanOrEqualTo(root.get(col), parseLong(value, fieldName));
            case LESS_THAN -> cb.lessThan(root.get(col), parseLong(value, fieldName));
            case LESS_THAN_OR_EQUAL -> cb.lessThanOrEqualTo(root.get(col), parseLong(value, fieldName));
            case CONTAINS -> cb.like(root.get(col), "%" + value + "%");
            case NOT_CONTAINS -> cb.notLike(root.get(col), "%" + value + "%");
            case STARTS_WITH -> cb.like(root.get(col), value + "%");
            case ENDS_WITH -> cb.like(root.get(col), "%" + value);
            case IS_NULL -> cb.isNull(root.get(col));
            case IS_NOT_NULL -> cb.isNotNull(root.get(col));
            case IN -> {
                String[] parts = value.split("\\|");
                if (isBigint) {
                    List<Long> values = Arrays.stream(parts).map(String::trim).map(Long::parseLong).toList();
                    yield root.get(col).in(values);
                }
                List<String> values = Arrays.stream(parts).map(String::trim).toList();
                yield root.get(col).in(values);
            }
        };
    }

    private Long parseLong(String value, String fieldName) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            throw new ValidationException("Filter value for '" + fieldName + "' must be a number");
        }
    }

    // --- Legacy filter (backward compatible) ---

    private Specification<DataEntity> buildFilterSpecification(Long tenantId, Long entityId,
                                                                String filter, List<MetaFieldDefinition> fieldDefs) {
        Specification<DataEntity> spec = (root, query, cb) ->
                cb.and(
                        cb.equal(root.get("tenantId"), tenantId),
                        cb.equal(root.get("entityId"), entityId),
                        cb.notEqual(root.get("status"), StatusConstants.DELETED)
                );

        String[] filterParts = filter.split(",");
        for (String part : filterParts) {
            String[] kv = part.split(":", 2);
            if (kv.length != 2) {
                continue;
            }
            String fieldName = kv[0].trim();
            String value = kv[1].trim();

            String columnName = fieldMapper.translateFilterField(fieldName, fieldDefs);
            if (columnName == null) {
                throw new ValidationException("Unknown filter field: " + fieldName);
            }

            final String col = columnName;
            if (col.startsWith("bigint")) {
                try {
                    final Long numValue = Long.parseLong(value);
                    spec = spec.and((root, query, cb) -> cb.equal(root.get(col), numValue));
                } catch (NumberFormatException e) {
                    throw new ValidationException("Filter value for '" + fieldName + "' must be a number");
                }
            } else {
                spec = spec.and((root, query, cb) -> cb.equal(root.get(col), value));
            }
        }

        return spec;
    }
}
