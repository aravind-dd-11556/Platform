package com.platform.service.meta;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.meta.FieldDefinitionCreateRequest;
import com.platform.model.dto.meta.FieldDefinitionResponse;
import com.platform.model.dto.meta.FieldDefinitionUpdateRequest;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.enums.FieldType;
import com.platform.model.mapper.FieldDefinitionMapper;
import com.platform.dbfirewall.cache.CacheNames;
import com.platform.model.enums.EventType;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import com.platform.service.event.EventPublisherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaFieldDefinitionService {

    private final MetaFieldDefinitionRepository repository;
    private final MetaEntityDefinitionRepository entityRepository;
    private final FieldDefinitionMapper mapper;
    private final EventPublisherService eventPublisher;

    @CacheEvict(value = CacheNames.FIELDS,
                key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #entityId")
    public FieldDefinitionResponse create(Long entityId, FieldDefinitionCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate parent entity exists
        entityRepository.findByIdAndTenantIdAndStatusNot(entityId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", entityId));

        // Check duplicate field name within entity
        if (repository.existsByTenantIdAndBigint02AndText01AndStatusNot(tenantId, entityId, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("FieldDefinition", "name", request.getName());
        }

        // Validate field-type-specific requirements
        validateFieldTypeRequirements(request.getFieldType(), request);

        MetaFieldDefinition entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType("FIELD_DEFINITION");
        entity.setEntityDefinitionId(entityId);
        entity.setStatus(StatusConstants.ACTIVE);

        // Auto-assign physical column (skip for computed field types)
        if (!isComputedField(request.getFieldType())) {
            String columnName = assignColumn(tenantId, entityId, request.getFieldType());
            entity.setColumnName(columnName);
        }

        // Auto-resolve lookupEntityId from lookupEntityName for LOOKUP fields
        if ("LOOKUP".equals(request.getFieldType()) && request.getLookupEntityName() != null) {
            entityRepository.findByTenantIdAndText01AndStatusNot(tenantId, request.getLookupEntityName(), StatusConstants.DELETED)
                    .ifPresent(targetEntity -> entity.setLookupEntityId(targetEntity.getId()));
        }

        MetaFieldDefinition saved = repository.save(entity);
        log.info("Created field definition: id={}, name={}, entityId={}, column={}", saved.getId(), saved.getName(), entityId, saved.getColumnName());
        eventPublisher.publishEntitySchemaEvent(EventType.FIELD_CREATED, tenantId,
                TenantContext.getUserId(), entityId, saved.getId(),
                java.util.Map.of("fieldName", saved.getName(), "fieldType", request.getFieldType()));
        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<FieldDefinitionResponse> findAll(Long entityId, int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        String physicalSort = translateSortField(sortBy);
        Sort sort = sortDir.equalsIgnoreCase("desc")
                ? Sort.by(physicalSort).descending()
                : Sort.by(physicalSort).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        return repository.findByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED, pageable)
                .map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public FieldDefinitionResponse findById(Long entityId, Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaFieldDefinition entity = repository.findByIdAndTenantIdAndBigint02AndStatusNot(id, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("FieldDefinition", id));
        return mapper.toResponse(entity);
    }

    @CacheEvict(value = CacheNames.FIELDS,
                key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #entityId")
    public FieldDefinitionResponse update(Long entityId, Long id, FieldDefinitionUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaFieldDefinition entity = repository.findByIdAndTenantIdAndBigint02AndStatusNot(id, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("FieldDefinition", id));

        if (request.getName() != null &&
                repository.existsByTenantIdAndBigint02AndText01AndIdNotAndStatusNot(tenantId, entityId, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("FieldDefinition", "name", request.getName());
        }

        mapper.updateEntity(request, entity);
        MetaFieldDefinition saved = repository.save(entity);
        log.info("Updated field definition: id={}, entityId={}", saved.getId(), entityId);
        eventPublisher.publishEntitySchemaEvent(EventType.FIELD_UPDATED, tenantId,
                TenantContext.getUserId(), entityId, id,
                java.util.Map.of("fieldId", id, "entityId", entityId));
        return mapper.toResponse(saved);
    }

    @CacheEvict(value = CacheNames.FIELDS,
                key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #entityId")
    public void delete(Long entityId, Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaFieldDefinition entity = repository.findByIdAndTenantIdAndBigint02AndStatusNot(id, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("FieldDefinition", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted field definition: id={}, entityId={}", id, entityId);
        eventPublisher.publishEntitySchemaEvent(EventType.FIELD_DELETED, tenantId,
                TenantContext.getUserId(), entityId, id,
                java.util.Map.of("fieldId", id, "entityId", entityId));
    }

    @Cacheable(value = CacheNames.FIELDS,
               key = "T(com.platform.common.context.TenantContext).getTenantIdOrDefault() + ':' + #entityId")
    @Transactional(readOnly = true)
    public List<MetaFieldDefinition> getCachedFieldDefinitions(Long entityId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return repository.findAllByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED);
    }

    private String translateSortField(String domainField) {
        return switch (domainField) {
            case "name" -> "text01";
            case "label" -> "text02";
            case "fieldType" -> "text03";
            case "sortOrder" -> "bigint03";
            case "createdAt" -> "createdAt";
            case "updatedAt" -> "updatedAt";
            default -> "id";
        };
    }

    private String assignColumn(Long tenantId, Long entityId, String fieldType) {
        List<MetaFieldDefinition> existingFields = repository.findAllByTenantIdAndBigint02AndStatusNot(
                tenantId, entityId, StatusConstants.DELETED);

        Set<String> usedColumns = existingFields.stream()
                .map(MetaFieldDefinition::getColumnName)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        boolean numeric = isNumericStorage(fieldType);
        String prefix = numeric ? "bigint" : "text";
        int maxColumns = 100;

        for (int i = 1; i <= maxColumns; i++) {
            String col = String.format("%s%02d", prefix, i);
            if (!usedColumns.contains(col)) {
                return col;
            }
        }
        throw new ValidationException(
                String.format("Maximum number of %s fields (100) reached for entity %d", prefix, entityId));
    }

    public static boolean isNumericStorage(String fieldType) {
        try {
            return switch (FieldType.valueOf(fieldType)) {
                case NUMBER, CHECKBOX, RATING, LOOKUP, USER_FIELD, PEOPLE,
                     PROGRESS, BUTTON, TIME_TRACKING -> true;
                default -> false;
            };
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isComputedField(String fieldType) {
        try {
            return switch (FieldType.valueOf(fieldType)) {
                case FORMULA, ROLLUP_SUMMARY, MIRROR -> true;
                default -> false;
            };
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void validateFieldTypeRequirements(String fieldType, FieldDefinitionCreateRequest request) {
        try {
            switch (FieldType.valueOf(fieldType)) {
                case LOOKUP -> {
                    if (request.getLookupEntityName() == null || request.getLookupEntityName().isBlank()) {
                        throw new ValidationException("LOOKUP fields require 'lookupEntityName'");
                    }
                    if (request.getLookupFieldName() == null || request.getLookupFieldName().isBlank()) {
                        throw new ValidationException("LOOKUP fields require 'lookupFieldName'");
                    }
                }
                case FORMULA -> {
                    if (request.getFormulaExpression() == null || request.getFormulaExpression().isBlank()) {
                        throw new ValidationException("FORMULA fields require 'formulaExpression'");
                    }
                }
                case ROLLUP_SUMMARY -> {
                    if (request.getRollupRelationshipId() == null) {
                        throw new ValidationException("ROLLUP_SUMMARY fields require 'rollupRelationshipId'");
                    }
                    if (request.getRollupFieldName() == null || request.getRollupFieldName().isBlank()) {
                        throw new ValidationException("ROLLUP_SUMMARY fields require 'rollupFieldName'");
                    }
                    if (request.getRollupFunction() == null || request.getRollupFunction().isBlank()) {
                        throw new ValidationException("ROLLUP_SUMMARY fields require 'rollupFunction'");
                    }
                }
                case MIRROR -> {
                    if (request.getMirrorRelationshipId() == null) {
                        throw new ValidationException("MIRROR fields require 'mirrorRelationshipId'");
                    }
                    if (request.getMirrorFieldName() == null || request.getMirrorFieldName().isBlank()) {
                        throw new ValidationException("MIRROR fields require 'mirrorFieldName'");
                    }
                }
                default -> { /* no extra validation */ }
            }
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Unknown field type: " + fieldType);
        }
    }
}
