package com.platform.service.meta;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.analytics.DashboardRequest;
import com.platform.model.dto.analytics.DashboardResponse;
import com.platform.model.dto.analytics.WidgetConfig;
import com.platform.model.entity.MetaDashboard;
import com.platform.model.mapper.DashboardMapper;
import com.platform.repository.meta.MetaDashboardRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaDashboardService {

    private final MetaDashboardRepository repository;
    private final DashboardMapper mapper;
    private final ObjectMapper objectMapper;

    private static final String ENTITY_TYPE = "DASHBOARD";

    public DashboardResponse create(DashboardRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        if (repository.existsByTenantIdAndEntityTypeAndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Dashboard", "name", request.getName());
        }

        MetaDashboard entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType(ENTITY_TYPE);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setOwnerUserId(SecurityUtils.getCurrentUserId());
        entity.setWidgetsJson(serializeWidgets(request.getWidgets()));

        MetaDashboard saved = repository.save(entity);
        log.info("Created dashboard: id={}, name={}", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DashboardResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        List<MetaDashboard> dashboards;
        if (userId != null) {
            dashboards = repository.findAccessibleDashboards(tenantId, userId, StatusConstants.DELETED);
        } else {
            dashboards = repository.findAllByTenantIdAndEntityTypeAndStatusNot(
                    tenantId, ENTITY_TYPE, StatusConstants.DELETED);
        }

        return dashboards.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DashboardResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaDashboard entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Dashboard", id));
        return toResponse(entity);
    }

    public DashboardResponse update(Long id, DashboardRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaDashboard entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Dashboard", id));

        if (request.getName() != null && repository.existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Dashboard", "name", request.getName());
        }

        mapper.updateEntity(request, entity);

        if (request.getWidgets() != null) {
            entity.setWidgetsJson(serializeWidgets(request.getWidgets()));
        }

        MetaDashboard saved = repository.save(entity);
        log.info("Updated dashboard: id={}", saved.getId());
        return toResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaDashboard entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Dashboard", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted dashboard: id={}", id);
    }

    private DashboardResponse toResponse(MetaDashboard entity) {
        DashboardResponse response = mapper.toResponse(entity);
        response.setWidgets(deserializeWidgets(entity.getWidgetsJson()));
        return response;
    }

    private String serializeWidgets(List<WidgetConfig> widgets) {
        if (widgets == null || widgets.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(widgets);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize widget configuration");
        }
    }

    private List<WidgetConfig> deserializeWidgets(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
