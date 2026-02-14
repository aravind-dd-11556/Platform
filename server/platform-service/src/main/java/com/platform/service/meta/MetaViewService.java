package com.platform.service.meta;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.meta.FilterCondition;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.dto.meta.SortConfig;
import com.platform.model.dto.meta.ViewCreateRequest;
import com.platform.model.dto.meta.ViewResponse;
import com.platform.model.dto.meta.ViewUpdateRequest;
import com.platform.model.entity.MetaView;
import com.platform.model.enums.FilterOperator;
import com.platform.model.enums.ViewType;
import com.platform.model.mapper.ViewMapper;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import com.platform.repository.meta.MetaViewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaViewService {

    private final MetaViewRepository repository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final MetaFieldDefinitionRepository fieldDefRepository;
    private final ViewMapper mapper;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "VIEW";
    private static final int MAX_JSON_LENGTH = 500;

    public ViewResponse create(ViewCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Validate entity exists
        entityDefRepository.findByIdAndTenantIdAndStatusNot(
                request.getEntityDefinitionId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", request.getEntityDefinitionId()));

        // Check duplicate name within entity
        if (repository.existsByTenantIdAndEntityTypeAndBigint01AndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getEntityDefinitionId(), request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("View", "name", request.getName());
        }

        // Validate viewType
        validateViewType(request.getViewType());

        // Validate columns, filter, sort
        Set<String> validFieldNames = loadFieldNames(tenantId, request.getEntityDefinitionId());
        validateColumns(request.getColumns(), validFieldNames);
        validateFilter(request.getFilter(), validFieldNames);

        // Validate view-type-specific config
        validateViewConfig(request.getViewType(), request.getConfig(), validFieldNames);

        // Serialize JSON fields
        String columnsJson = serializeColumns(request.getColumns());
        String filterJson = serializeFilter(request.getFilter());
        String sortJson = serializeSort(request.getSort());
        String configJson = serializeConfig(request.getConfig());

        // Enforce 500-char limit
        validateJsonLength(columnsJson, "columns");
        validateJsonLength(filterJson, "filter");
        validateJsonLength(sortJson, "sort");

        // If setting as default, unset existing default
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            unsetDefaultView(tenantId, request.getEntityDefinitionId());
        }

        MetaView entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType(ENTITY_TYPE);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setColumnsJson(columnsJson);
        entity.setFilterJson(filterJson);
        entity.setSortJson(sortJson);
        entity.setConfigJson(configJson);

        MetaView saved = repository.save(entity);
        log.info("Created view: id={}, name={}, entityId={}", saved.getId(), saved.getName(), request.getEntityDefinitionId());
        return toViewResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ViewResponse> findAllForEntity(Long entityDefinitionId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();

        List<MetaView> views;
        if (userId != null) {
            views = repository.findAccessibleViews(tenantId, entityDefinitionId, userId, StatusConstants.DELETED);
        } else {
            views = repository.findAllByTenantIdAndEntityTypeAndBigint01AndStatusNot(
                    tenantId, ENTITY_TYPE, entityDefinitionId, StatusConstants.DELETED);
        }

        return views.stream().map(this::toViewResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ViewResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaView entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("View", id));
        return toViewResponse(entity);
    }

    public ViewResponse update(Long id, ViewUpdateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaView entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("View", id));

        // Check duplicate name if changing
        if (request.getName() != null && repository.existsByTenantIdAndEntityTypeAndBigint01AndText01AndIdNotAndStatusNot(
                tenantId, ENTITY_TYPE, entity.getEntityDefinitionId(), request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("View", "name", request.getName());
        }

        if (request.getViewType() != null) {
            validateViewType(request.getViewType());
        }

        Set<String> validFieldNames = loadFieldNames(tenantId, entity.getEntityDefinitionId());
        validateColumns(request.getColumns(), validFieldNames);
        validateFilter(request.getFilter(), validFieldNames);

        // Validate view-type-specific config (use new viewType if provided, otherwise existing)
        String effectiveViewType = request.getViewType() != null ? request.getViewType() : entity.getViewType();
        validateViewConfig(effectiveViewType, request.getConfig(), validFieldNames);

        // If setting as default, unset existing
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            unsetDefaultView(tenantId, entity.getEntityDefinitionId());
        }

        mapper.updateEntity(request, entity);

        // Update JSON fields if provided
        if (request.getColumns() != null) {
            String json = serializeColumns(request.getColumns());
            validateJsonLength(json, "columns");
            entity.setColumnsJson(json);
        }
        if (request.getFilter() != null) {
            String json = serializeFilter(request.getFilter());
            validateJsonLength(json, "filter");
            entity.setFilterJson(json);
        }
        if (request.getSort() != null) {
            String json = serializeSort(request.getSort());
            validateJsonLength(json, "sort");
            entity.setSortJson(json);
        }
        if (request.getConfig() != null) {
            String json = serializeConfig(request.getConfig());
            entity.setConfigJson(json);
        }

        MetaView saved = repository.save(entity);
        log.info("Updated view: id={}", saved.getId());
        return toViewResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaView entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("View", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted view: id={}", id);
    }

    public ViewResponse setDefault(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaView entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("View", id));

        unsetDefaultView(tenantId, entity.getEntityDefinitionId());
        entity.setIsDefault(true);
        MetaView saved = repository.save(entity);
        log.info("Set default view: id={}, entityId={}", id, entity.getEntityDefinitionId());
        return toViewResponse(saved);
    }

    // --- Response builder with JSON deserialization ---

    private ViewResponse toViewResponse(MetaView entity) {
        ViewResponse response = mapper.toResponse(entity);
        response.setColumns(deserializeColumns(entity.getColumnsJson()));
        response.setFilter(deserializeFilter(entity.getFilterJson()));
        response.setSort(deserializeSort(entity.getSortJson()));
        response.setConfig(deserializeConfig(entity.getConfigJson()));
        return response;
    }

    // --- Validation ---

    private void validateViewType(String viewType) {
        try {
            ViewType.valueOf(viewType);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Unknown view type: " + viewType);
        }
    }

    private Set<String> loadFieldNames(Long tenantId, Long entityDefinitionId) {
        return fieldDefRepository.findAllByTenantIdAndBigint02AndStatusNot(
                tenantId, entityDefinitionId, StatusConstants.DELETED)
                .stream()
                .map(fd -> fd.getName())
                .collect(Collectors.toSet());
    }

    private void validateColumns(List<String> columns, Set<String> validFieldNames) {
        if (columns == null || columns.isEmpty()) return;
        for (String col : columns) {
            if (!validFieldNames.contains(col)) {
                throw new ValidationException("Unknown column field: " + col);
            }
        }
    }

    private void validateFilter(FilterConfig filter, Set<String> validFieldNames) {
        if (filter == null || filter.getConditions() == null || filter.getConditions().isEmpty()) return;

        String logic = filter.getLogic();
        if (logic != null && !"AND".equalsIgnoreCase(logic) && !"OR".equalsIgnoreCase(logic)) {
            throw new ValidationException("Filter logic must be 'AND' or 'OR'");
        }

        for (FilterCondition condition : filter.getConditions()) {
            if (condition.getField() == null || condition.getField().isBlank()) {
                throw new ValidationException("Filter condition requires a 'field'");
            }
            if (!validFieldNames.contains(condition.getField())) {
                throw new ValidationException("Unknown filter field: " + condition.getField());
            }
            if (condition.getOp() == null || condition.getOp().isBlank()) {
                throw new ValidationException("Filter condition requires an 'op'");
            }
            try {
                FilterOperator.valueOf(condition.getOp());
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Unknown filter operator: " + condition.getOp());
            }
        }
    }

    private void validateJsonLength(String json, String fieldName) {
        if (json != null && json.length() > MAX_JSON_LENGTH) {
            throw new ValidationException("View " + fieldName + " configuration exceeds maximum length (" +
                    MAX_JSON_LENGTH + " chars). Simplify the configuration.");
        }
    }

    private void unsetDefaultView(Long tenantId, Long entityDefinitionId) {
        repository.findByTenantIdAndEntityTypeAndBigint01AndBigint03AndStatusNot(
                tenantId, ENTITY_TYPE, entityDefinitionId, 1L, StatusConstants.DELETED)
                .ifPresent(existing -> {
                    existing.setIsDefault(false);
                    repository.save(existing);
                });
    }

    // --- JSON serialization/deserialization ---

    private String serializeColumns(List<String> columns) {
        if (columns == null || columns.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(columns);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize columns configuration");
        }
    }

    private List<String> deserializeColumns(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String serializeFilter(FilterConfig filter) {
        if (filter == null || filter.getConditions() == null || filter.getConditions().isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(filter);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize filter configuration");
        }
    }

    private FilterConfig deserializeFilter(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, FilterConfig.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String serializeSort(List<SortConfig> sort) {
        if (sort == null || sort.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(sort);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize sort configuration");
        }
    }

    private List<SortConfig> deserializeSort(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String serializeConfig(Map<String, Object> config) {
        if (config == null || config.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(config);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize view config");
        }
    }

    private Map<String, Object> deserializeConfig(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private void validateViewConfig(String viewType, Map<String, Object> config, Set<String> validFieldNames) {
        if (config == null || config.isEmpty()) return;
        if (viewType == null) return;

        ViewType type;
        try {
            type = ViewType.valueOf(viewType);
        } catch (IllegalArgumentException e) {
            return; // viewType validation is handled separately
        }

        switch (type) {
            case KANBAN -> {
                // Kanban requires groupByField — must reference a valid entity field
                Object groupByField = config.get("groupByField");
                if (groupByField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Kanban groupByField references unknown field: " + fieldName);
                    }
                }
            }
            case CALENDAR -> {
                // Calendar requires startDateField, optionally endDateField
                Object startDateField = config.get("startDateField");
                if (startDateField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Calendar startDateField references unknown field: " + fieldName);
                    }
                }
                Object endDateField = config.get("endDateField");
                if (endDateField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Calendar endDateField references unknown field: " + fieldName);
                    }
                }
            }
            case TIMELINE -> {
                // Timeline requires startDateField and endDateField
                Object startDateField = config.get("startDateField");
                if (startDateField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Timeline startDateField references unknown field: " + fieldName);
                    }
                }
                Object endDateField = config.get("endDateField");
                if (endDateField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Timeline endDateField references unknown field: " + fieldName);
                    }
                }
                Object groupByField = config.get("groupByField");
                if (groupByField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Timeline groupByField references unknown field: " + fieldName);
                    }
                }
            }
            case GALLERY -> {
                // Gallery optionally has imageField and titleField
                Object imageField = config.get("imageField");
                if (imageField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Gallery imageField references unknown field: " + fieldName);
                    }
                }
                Object titleField = config.get("titleField");
                if (titleField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Gallery titleField references unknown field: " + fieldName);
                    }
                }
            }
            case CHART -> {
                // Chart optionally has xAxisField, yAxisField
                Object xAxisField = config.get("xAxisField");
                if (xAxisField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Chart xAxisField references unknown field: " + fieldName);
                    }
                }
                Object yAxisField = config.get("yAxisField");
                if (yAxisField instanceof String fieldName) {
                    if (!validFieldNames.contains(fieldName)) {
                        throw new ValidationException("Chart yAxisField references unknown field: " + fieldName);
                    }
                }
            }
            case SHEET, CUSTOM -> {
                // No additional config validation needed
            }
        }
    }
}
