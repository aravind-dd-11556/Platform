package com.platform.service.form;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.form.*;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaForm;
import com.platform.repository.data.DataEntityRepository;
import com.platform.service.data.DynamicFieldMapper;
import com.platform.service.data.RecordService;
import com.platform.service.meta.MetaFieldDefinitionService;
import com.platform.service.meta.MetaFormService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class FormSubmissionService {

    private final MetaFormService formService;
    private final RecordService recordService;
    private final MetaFieldDefinitionService fieldDefService;
    private final DataEntityRepository dataEntityRepository;
    private final DynamicFieldMapper fieldMapper;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;

    /**
     * Submit form data (authenticated user).
     * Delegates to RecordService which handles security, validation, events, etc.
     */
    public Map<String, Object> submitAuthenticated(Long formId, Map<String, Object> data) {
        MetaForm form = formService.getEntity(formId);
        validateFormAcceptsSubmissions(form);

        Map<String, Object> filteredData = filterAndValidateSubmission(form, data);
        Map<String, Object> result = recordService.create(form.getEntityDefinitionId(), filteredData);

        formService.incrementResponseCount(formId);
        log.info("Form submission (authenticated): formId={}, recordId={}", formId, result.get("id"));
        return result;
    }

    /**
     * Submit form data (public, unauthenticated).
     * Bypasses security — creates record directly with system-level access.
     */
    public Map<String, Object> submitPublic(String slug, Map<String, Object> data) {
        MetaForm form = formService.getEntityBySlug(slug);

        if (!form.getIsPublished()) {
            throw new ValidationException("This form is currently closed");
        }
        if (!form.getIsPublic()) {
            throw new ValidationException("This form is not publicly accessible");
        }

        Map<String, Object> filteredData = filterAndValidateSubmission(form, data);

        // Set tenant context from form (no user auth available)
        try {
            TenantContext.setTenantId(form.getTenantId());
            TenantContext.setSystemExecution(true);

            Long entityId = form.getEntityDefinitionId();
            List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);

            DataEntity entity = new DataEntity();
            entity.setTenantId(form.getTenantId());
            entity.setEntityId(entityId);
            entity.setStatus(StatusConstants.ACTIVE);

            fieldMapper.mapToEntity(filteredData, fieldDefs, entity);

            DataEntity saved = dataEntityRepository.save(entity);
            formService.incrementResponseCount(form.getId());

            log.info("Form submission (public): formId={}, slug={}, recordId={}",
                    form.getId(), slug, saved.getId());

            Map<String, Object> result = fieldMapper.mapToResponse(saved, fieldDefs);
            return result;
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * List form responses (records for the form's entity).
     */
    @Transactional(readOnly = true)
    public Page<Map<String, Object>> getResponses(Long formId, int page, int size) {
        MetaForm form = formService.getEntity(formId);
        return recordService.findAll(form.getEntityDefinitionId(), page, size, "id", "desc", null);
    }

    /**
     * Get form response analytics.
     */
    @Transactional(readOnly = true)
    public FormStatsResponse getStats(Long formId) {
        MetaForm form = formService.getEntity(formId);
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long entityId = form.getEntityDefinitionId();

        // Total responses
        Query countQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM data_entity WHERE entity_id = :entityId AND tenant_id = :tenantId AND status <> 'DELETED'");
        countQuery.setParameter("entityId", entityId);
        countQuery.setParameter("tenantId", tenantId);
        Long totalResponses = ((Number) countQuery.getSingleResult()).longValue();

        // Today's responses
        Query todayQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM data_entity WHERE entity_id = :entityId AND tenant_id = :tenantId " +
                "AND status <> 'DELETED' AND created_at >= :today");
        todayQuery.setParameter("entityId", entityId);
        todayQuery.setParameter("tenantId", tenantId);
        todayQuery.setParameter("today", LocalDate.now().atStartOfDay());
        Long todayResponses = ((Number) todayQuery.getSingleResult()).longValue();

        // Per-field stats
        List<FormFieldConfig> formFields = deserializeFields(form.getFieldsJson());
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        Map<String, MetaFieldDefinition> fieldDefMap = fieldDefs.stream()
                .collect(Collectors.toMap(MetaFieldDefinition::getName, f -> f, (a, b) -> a));

        List<FieldStat> fieldStats = new ArrayList<>();
        for (FormFieldConfig fc : formFields) {
            if (fc.getHidden() != null && fc.getHidden()) continue;

            MetaFieldDefinition fd = fieldDefMap.get(fc.getFieldName());
            if (fd == null || fd.getColumnName() == null) continue;

            String dbColumn = toDbColumn(fd.getColumnName());
            String label = fc.getLabel() != null ? fc.getLabel() : (fd.getLabel() != null ? fd.getLabel() : fc.getFieldName());

            // Count non-null responses for this field
            Query fieldCountQuery = entityManager.createNativeQuery(
                    "SELECT COUNT(*) FROM data_entity WHERE entity_id = :entityId AND tenant_id = :tenantId " +
                    "AND status <> 'DELETED' AND " + dbColumn + " IS NOT NULL");
            fieldCountQuery.setParameter("entityId", entityId);
            fieldCountQuery.setParameter("tenantId", tenantId);
            Long fieldResponseCount = ((Number) fieldCountQuery.getSingleResult()).longValue();

            // Top values for text fields (PICKLIST, TEXT, etc.)
            List<ValueCount> topValues = null;
            if (dbColumn.startsWith("text_")) {
                try {
                    Query topQuery = entityManager.createNativeQuery(
                            "SELECT " + dbColumn + " as val, COUNT(*) as cnt FROM data_entity " +
                            "WHERE entity_id = :entityId AND tenant_id = :tenantId AND status <> 'DELETED' " +
                            "AND " + dbColumn + " IS NOT NULL " +
                            "GROUP BY " + dbColumn + " ORDER BY cnt DESC LIMIT 10");
                    topQuery.setParameter("entityId", entityId);
                    topQuery.setParameter("tenantId", tenantId);

                    @SuppressWarnings("unchecked")
                    List<Object[]> rows = topQuery.getResultList();
                    topValues = rows.stream()
                            .map(row -> new ValueCount(
                                    row[0] != null ? row[0].toString() : "",
                                    ((Number) row[1]).longValue()))
                            .collect(Collectors.toList());
                } catch (Exception e) {
                    log.warn("Failed to get top values for field {}: {}", fc.getFieldName(), e.getMessage());
                }
            }

            fieldStats.add(new FieldStat(fc.getFieldName(), label, fieldResponseCount, topValues));
        }

        return new FormStatsResponse(totalResponses, todayResponses, fieldStats);
    }

    // --- Private helpers ---

    private void validateFormAcceptsSubmissions(MetaForm form) {
        if (!form.getIsPublished()) {
            throw new ValidationException("This form is not published");
        }
    }

    private Map<String, Object> filterAndValidateSubmission(MetaForm form, Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            throw new ValidationException("Submission data cannot be empty");
        }

        List<FormFieldConfig> formFields = deserializeFields(form.getFieldsJson());
        if (formFields == null || formFields.isEmpty()) {
            throw new ValidationException("Form has no field configuration");
        }

        // Build set of allowed field names from form config
        Set<String> allowedFields = formFields.stream()
                .map(FormFieldConfig::getFieldName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Filter submission data to only include form fields
        Map<String, Object> filteredData = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            if (allowedFields.contains(entry.getKey())) {
                filteredData.put(entry.getKey(), entry.getValue());
            }
        }

        // Evaluate conditional logic to determine visible/required fields
        Set<String> hiddenFields = new HashSet<>();
        Set<String> requiredByLogic = new HashSet<>();
        Set<String> unrequiredByLogic = new HashSet<>();

        List<ConditionalRule> rules = deserializeRules(form.getConditionalLogicJson());
        if (rules != null) {
            for (ConditionalRule rule : rules) {
                if (evaluateCondition(rule, filteredData)) {
                    for (ConditionalAction action : rule.getActions()) {
                        switch (action.getType()) {
                            case "HIDE" -> hiddenFields.add(action.getTargetField());
                            case "SHOW" -> hiddenFields.remove(action.getTargetField());
                            case "REQUIRE" -> requiredByLogic.add(action.getTargetField());
                            case "UNREQUIRE" -> unrequiredByLogic.add(action.getTargetField());
                        }
                    }
                }
            }
        }

        // Validate required fields (form-level + conditional logic)
        for (FormFieldConfig fc : formFields) {
            String fieldName = fc.getFieldName();
            if (hiddenFields.contains(fieldName)) continue; // Hidden fields skip validation

            boolean isRequired = Boolean.TRUE.equals(fc.getRequired());
            if (requiredByLogic.contains(fieldName)) isRequired = true;
            if (unrequiredByLogic.contains(fieldName)) isRequired = false;

            if (isRequired) {
                Object value = filteredData.get(fieldName);
                if (value == null || (value instanceof String s && s.isBlank())) {
                    String label = fc.getLabel() != null ? fc.getLabel() : fieldName;
                    throw new ValidationException(label + " is required");
                }
            }
        }

        // Apply default values for fields not provided
        for (FormFieldConfig fc : formFields) {
            if (fc.getDefaultValue() != null && !filteredData.containsKey(fc.getFieldName())) {
                filteredData.put(fc.getFieldName(), fc.getDefaultValue());
            }
        }

        return filteredData;
    }

    private boolean evaluateCondition(ConditionalRule rule, Map<String, Object> data) {
        Object sourceValue = data.get(rule.getSourceField());
        String sourceStr = sourceValue != null ? sourceValue.toString() : "";
        String compareValue = rule.getValue() != null ? rule.getValue() : "";

        return switch (rule.getOperator()) {
            case "EQUALS" -> sourceStr.equalsIgnoreCase(compareValue);
            case "NOT_EQUALS" -> !sourceStr.equalsIgnoreCase(compareValue);
            case "CONTAINS" -> sourceStr.toLowerCase().contains(compareValue.toLowerCase());
            case "IS_EMPTY" -> sourceStr.isEmpty();
            case "IS_NOT_EMPTY" -> !sourceStr.isEmpty();
            default -> false;
        };
    }

    private String toDbColumn(String jpaProperty) {
        // text01 → text_01, bigint05 → bigint_05
        return jpaProperty.replaceAll("(text|bigint)(\\d{2})", "$1_$2");
    }

    private List<FormFieldConfig> deserializeFields(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private List<ConditionalRule> deserializeRules(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
