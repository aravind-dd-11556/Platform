package com.platform.service.meta;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.analytics.*;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.model.dto.meta.SortConfig;
import com.platform.model.entity.MetaReport;
import com.platform.model.mapper.ReportMapper;
import com.platform.repository.meta.MetaReportRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.analytics.AggregationService;
import com.platform.service.data.RecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MetaReportService {

    private final MetaReportRepository repository;
    private final ReportMapper mapper;
    private final ObjectMapper objectMapper;
    private final AggregationService aggregationService;
    private final RecordService recordService;

    private static final String ENTITY_TYPE = "REPORT";

    public ReportResponse create(ReportRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        if (repository.existsByTenantIdAndEntityTypeAndText01AndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Report", "name", request.getName());
        }

        MetaReport entity = mapper.toEntity(request);
        entity.setTenantId(tenantId);
        entity.setEntityType(ENTITY_TYPE);
        entity.setStatus(StatusConstants.ACTIVE);
        entity.setOwnerUserId(SecurityUtils.getCurrentUserId());

        entity.setColumnsJson(serializeList(request.getColumns()));
        entity.setFilterJson(serializeFilter(request.getFilter()));
        entity.setGroupByJson(serializeList(request.getGroupByFields()));
        entity.setSortJson(serializeSort(request.getSort()));

        MetaReport saved = repository.save(entity);
        log.info("Created report: id={}, name={}", saved.getId(), saved.getName());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ReportResponse> findAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        List<MetaReport> reports;
        if (userId != null) {
            reports = repository.findAccessibleReports(tenantId, userId, StatusConstants.DELETED);
        } else {
            reports = repository.findAllByTenantIdAndEntityTypeAndStatusNot(
                    tenantId, ENTITY_TYPE, StatusConstants.DELETED);
        }

        return reports.stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ReportResponse findById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaReport entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Report", id));
        return toResponse(entity);
    }

    public ReportResponse update(Long id, ReportRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaReport entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Report", id));

        if (request.getName() != null && repository.existsByTenantIdAndEntityTypeAndText01AndIdNotAndStatusNot(
                tenantId, ENTITY_TYPE, request.getName(), id, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Report", "name", request.getName());
        }

        mapper.updateEntity(request, entity);

        if (request.getColumns() != null) {
            entity.setColumnsJson(serializeList(request.getColumns()));
        }
        if (request.getFilter() != null) {
            entity.setFilterJson(serializeFilter(request.getFilter()));
        }
        if (request.getGroupByFields() != null) {
            entity.setGroupByJson(serializeList(request.getGroupByFields()));
        }
        if (request.getSort() != null) {
            entity.setSortJson(serializeSort(request.getSort()));
        }

        MetaReport saved = repository.save(entity);
        log.info("Updated report: id={}", saved.getId());
        return toResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaReport entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Report", id));
        entity.setStatus(StatusConstants.DELETED);
        repository.save(entity);
        log.info("Soft-deleted report: id={}", id);
    }

    @Transactional(readOnly = true)
    public ReportExecutionResponse execute(Long id, int page, int size) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        MetaReport entity = repository.findByIdAndTenantIdAndEntityTypeAndStatusNot(
                id, tenantId, ENTITY_TYPE, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Report", id));

        String reportType = entity.getReportType();

        if ("AGGREGATE".equalsIgnoreCase(reportType)) {
            return executeAggregateReport(entity);
        } else {
            return executeTabularReport(entity, page, size);
        }
    }

    private ReportExecutionResponse executeAggregateReport(MetaReport entity) {
        List<String> groupByFields = deserializeList(entity.getGroupByJson());
        String groupByField = (groupByFields != null && !groupByFields.isEmpty()) ? groupByFields.get(0) : null;

        AggregationRequest req = AggregationRequest.builder()
                .entityId(entity.getEntityDefinitionId())
                .metric(entity.getMetricFunction() != null ? entity.getMetricFunction() : "COUNT")
                .metricField(entity.getMetricField())
                .groupByField(groupByField)
                .filter(deserializeFilter(entity.getFilterJson()))
                .limit(50)
                .build();

        AggregationResponse aggregation = aggregationService.aggregate(req);

        return ReportExecutionResponse.builder()
                .reportType("AGGREGATE")
                .aggregation(aggregation)
                .build();
    }

    private ReportExecutionResponse executeTabularReport(MetaReport entity, int page, int size) {
        FilterConfig filter = deserializeFilter(entity.getFilterJson());
        List<SortConfig> sorts = deserializeSort(entity.getSortJson());

        String sortBy = "id";
        String sortDir = "DESC";
        if (sorts != null && !sorts.isEmpty()) {
            sortBy = sorts.get(0).getField();
            sortDir = sorts.get(0).getDir() != null ? sorts.get(0).getDir() : "ASC";
        }

        Page<Map<String, Object>> resultPage = recordService.findAllWithFilter(
                entity.getEntityDefinitionId(), page, size, sortBy, sortDir, filter);

        return ReportExecutionResponse.builder()
                .reportType("TABULAR")
                .data(resultPage.getContent())
                .page(page)
                .pageSize(size)
                .total(resultPage.getTotalElements())
                .hasMore(resultPage.hasNext())
                .build();
    }

    private ReportResponse toResponse(MetaReport entity) {
        ReportResponse response = mapper.toResponse(entity);
        response.setColumns(deserializeList(entity.getColumnsJson()));
        response.setFilter(deserializeFilter(entity.getFilterJson()));
        response.setGroupByFields(deserializeList(entity.getGroupByJson()));
        response.setSort(deserializeSort(entity.getSortJson()));
        return response;
    }

    // --- JSON helpers ---

    private String serializeList(List<String> list) {
        if (list == null || list.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize list");
        }
    }

    private List<String> deserializeList(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String serializeFilter(FilterConfig filter) {
        if (filter == null) return null;
        try {
            return objectMapper.writeValueAsString(filter);
        } catch (JsonProcessingException e) {
            throw new ValidationException("Failed to serialize filter");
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
            throw new ValidationException("Failed to serialize sort");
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
}
