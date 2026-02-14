package com.platform.service.meta;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.form.*;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaForm;
import com.platform.model.mapper.FormMapper;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFormRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.meta.MetaFieldDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaFormService {

    private final MetaFormRepository repository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final MetaFieldDefinitionService fieldDefService;
    private final FormMapper mapper;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "FORM";

    public FormResponse create(FormRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate entity exists
        if (request.getEntityDefinitionId() == null) {
            throw new ValidationException("entityDefinitionId is required");
        }
        entityDefRepository.findByIdAndTenantIdAndStatusNot(
                request.getEntityDefinitionId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", request.getEntityDefinitionId()));

        // Check duplicate name
        if (repository.existsByTenantIdAndEntityTypeAndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Form", "name", request.getName());
        }

        // Validate form fields reference valid entity field definitions
        if (request.getFields() != null && !request.getFields().isEmpty()) {
            validateFieldNames(request.getEntityDefinitionId(), request.getFields());
        }

        MetaForm entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType(ENTITY_TYPE);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setOwnerUserId(SecurityUtils.getCurrentUserId());
        entity.setIsPublished(false);
        entity.setResponseCount(0L);

        // Generate unique slug
        entity.setSlug(UUID.randomUUID().toString().substring(0, 8));

        // Serialize JSON fields
        entity.setFieldsJson(serializeJson(request.getFields()));
        entity.setPagesJson(serializeJson(request.getPages()));
        entity.setConditionalLogicJson(serializeJson(request.getConditionalRules()));
        entity.setSettingsJson(serializeJson(request.getSettings()));

        MetaForm saved = repository.save(entity);
        log.info("Created form: id={}, name={}, slug={}", saved.getId(), saved.getName(), saved.getSlug());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FormResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        List<MetaForm> forms;
        if (userId != null) {
            forms = repository.findAccessibleForms(tenantId, userId, StatusConstants.DELETED);
        } else {
            forms = repository.findAllByTenantIdAndEntityTypeAndStatusNot(
                    tenantId, ENTITY_TYPE, StatusConstants.DELETED);
        }

        return forms.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public FormResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaForm entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));
        return toResponse(entity);
    }

    @Transactional(readOnly = true)
    public FormResponse findBySlug(String slug) {
        MetaForm entity = repository.findBySlug(slug, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", 0L));

        if (!entity.getIsPublished()) {
            throw new ValidationException("This form is currently closed");
        }
        if (!entity.getIsPublic()) {
            throw new ValidationException("This form is not publicly accessible");
        }

        return toResponse(entity);
    }

    public FormResponse update(Long id, FormRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaForm entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));

        if (request.getName() != null && repository.existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Form", "name", request.getName());
        }

        // Validate field references if fields are being updated
        Long entityDefId = request.getEntityDefinitionId() != null
                ? request.getEntityDefinitionId() : entity.getEntityDefinitionId();
        if (request.getFields() != null && !request.getFields().isEmpty()) {
            validateFieldNames(entityDefId, request.getFields());
        }

        mapper.updateEntity(request, entity);

        if (request.getFields() != null) {
            entity.setFieldsJson(serializeJson(request.getFields()));
        }
        if (request.getPages() != null) {
            entity.setPagesJson(serializeJson(request.getPages()));
        }
        if (request.getConditionalRules() != null) {
            entity.setConditionalLogicJson(serializeJson(request.getConditionalRules()));
        }
        if (request.getSettings() != null) {
            entity.setSettingsJson(serializeJson(request.getSettings()));
        }

        MetaForm saved = repository.save(entity);
        log.info("Updated form: id={}", saved.getId());
        return toResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaForm entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted form: id={}", id);
    }

    public FormResponse publish(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaForm entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));
        entity.setIsPublished(true);
        repository.save(entity);
        log.info("Published form: id={}", id);
        return toResponse(entity);
    }

    public FormResponse unpublish(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaForm entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));
        entity.setIsPublished(false);
        repository.save(entity);
        log.info("Unpublished form: id={}", id);
        return toResponse(entity);
    }

    public void incrementResponseCount(Long id) {
        repository.incrementResponseCount(id);
    }

    /**
     * Get the raw MetaForm entity for submission service (avoids re-lookup).
     */
    @Transactional(readOnly = true)
    public MetaForm getEntity(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", id));
    }

    @Transactional(readOnly = true)
    public MetaForm getEntityBySlug(String slug) {
        return repository.findBySlug(slug, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Form", 0L));
    }

    // --- Private helpers ---

    private void validateFieldNames(Long entityDefId, List<FormFieldConfig> fields) {
        List<MetaFieldDefinition> entityFields = fieldDefService.getCachedFieldDefinitions(entityDefId);
        Set<String> validNames = entityFields.stream()
                .map(MetaFieldDefinition::getName)
                .collect(Collectors.toSet());

        for (FormFieldConfig fc : fields) {
            if (fc.getFieldName() != null && !validNames.contains(fc.getFieldName())) {
                throw new ValidationException("Field '" + fc.getFieldName() + "' does not exist on the target entity");
            }
        }
    }

    private FormResponse toResponse(MetaForm entity) {
        FormResponse response = mapper.toResponse(entity);
        response.setFields(deserializeJson(entity.getFieldsJson(), new TypeReference<>() {}));
        response.setPages(deserializeJson(entity.getPagesJson(), new TypeReference<>() {}));
        response.setConditionalRules(deserializeJson(entity.getConditionalLogicJson(), new TypeReference<>() {}));
        response.setSettings(deserializeJson(entity.getSettingsJson(), new TypeReference<FormSettings>() {}));
        return response;
    }

    private String serializeJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize form configuration");
        }
    }

    private <T> T deserializeJson(String json, TypeReference<T> typeRef) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
