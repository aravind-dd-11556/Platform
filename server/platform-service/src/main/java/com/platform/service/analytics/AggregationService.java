package com.platform.service.analytics;

import com.platform.common.context.TenantContext;
import com.platform.model.dto.analytics.AggregationRequest;
import com.platform.model.dto.analytics.AggregationResponse;
import com.platform.model.dto.analytics.AggregationResult;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.security.SecurityUtils;
import com.platform.service.acl.RecordSecurityService;
import com.platform.service.acl.RecordSecurityService.RecordAccessScope;
import com.platform.service.data.DynamicFieldMapper;
import com.platform.service.meta.MetaFieldDefinitionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class AggregationService {

    private final EntityManager entityManager;
    private final MetaFieldDefinitionService fieldDefService;
    private final MetaEntityDefinitionRepository entityDefRepo;
    private final RecordSecurityService securityService;
    private final DynamicFieldMapper fieldMapper;
    private final AggregationQueryBuilder queryBuilder;

    public AggregationResponse aggregate(AggregationRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long entityId = request.getEntityId();

        // Load entity definition
        MetaEntityDefinition entityDef = entityDefRepo
                .findByIdAndTenantIdAndStatusNot(entityId, tenantId, "DELETED")
                .orElseThrow(() -> new EntityNotFoundException("Entity not found: " + entityId));

        // Load field definitions
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);

        // Check security scope
        Long userId = SecurityUtils.getCurrentUserId();
        List<Long> roleIds = SecurityUtils.getCurrentRoleIds();
        RecordAccessScope scope = securityService.getRecordAccessScope(tenantId, entityId, userId, roleIds);

        if (scope.type() == RecordAccessScope.ScopeType.NONE) {
            return AggregationResponse.builder()
                    .entityId(entityId)
                    .entityName(entityDef.getName())
                    .metric(request.getMetric())
                    .metricField(request.getMetricField())
                    .groupByField(request.getGroupByField())
                    .results(List.of())
                    .total(0.0)
                    .build();
        }

        // Resolve physical columns
        String metricPhysicalCol = null;
        String metricFieldType = null;
        if (request.getMetricField() != null) {
            metricPhysicalCol = fieldMapper.translateFilterField(request.getMetricField(), fieldDefs);
            MetaFieldDefinition metricFd = findFieldDef(request.getMetricField(), fieldDefs);
            metricFieldType = metricFd != null ? metricFd.getFieldType() : null;
        }

        String groupByPhysicalCol = null;
        if (request.getGroupByField() != null) {
            groupByPhysicalCol = fieldMapper.translateFilterField(request.getGroupByField(), fieldDefs);
        }

        // Security filter IDs
        Set<Long> securityIds = scope.type() == RecordAccessScope.ScopeType.FILTERED
                ? scope.grantedRecordIds()
                : null;

        int limit = request.getLimit() != null ? request.getLimit() : 50;

        // Resolve time-series grouping
        String timeGrouping = request.getTimeGrouping();
        String timeDbCol = null;
        if (timeGrouping != null) {
            String timeField = request.getTimeField() != null ? request.getTimeField() : "createdAt";
            timeDbCol = AggregationQueryBuilder.toDbColumn(timeField);
            if (timeDbCol == null) {
                timeDbCol = fieldMapper.translateFilterField(timeField, fieldDefs);
                if (timeDbCol != null) timeDbCol = AggregationQueryBuilder.toDbColumn(timeDbCol);
            }
        }

        // Build and execute query
        AggregationQueryBuilder.NativeQuerySpec spec = queryBuilder.build(
                entityId, tenantId, request.getMetric(),
                metricPhysicalCol, metricFieldType,
                groupByPhysicalCol,
                request.getFilter(), fieldDefs,
                securityIds, limit,
                timeGrouping, timeDbCol);

        log.debug("Aggregation SQL: {}", spec.sql());

        Query query = entityManager.createNativeQuery(spec.sql());
        for (Map.Entry<String, Object> entry : spec.params().entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }

        @SuppressWarnings("unchecked")
        List<?> rawRows = query.getResultList();

        // Normalize: single-column queries return List<Object>, multi-column return List<Object[]>
        List<Object[]> rows = new ArrayList<>();
        for (Object rawRow : rawRows) {
            if (rawRow instanceof Object[] arr) {
                rows.add(arr);
            } else {
                rows.add(new Object[]{rawRow});
            }
        }

        // Map results
        List<AggregationResult> results = new ArrayList<>();
        double grandTotal = 0.0;
        boolean hasGroupBy = (request.getGroupByField() != null && groupByPhysicalCol != null) || timeGrouping != null;
        boolean hasMetricValue = !"COUNT".equalsIgnoreCase(request.getMetric()) && metricPhysicalCol != null;

        for (Object[] row : rows) {
            int idx = 0;
            String groupValue = null;
            if (hasGroupBy) {
                groupValue = row[idx] != null ? row[idx].toString() : null;
                idx++;
            }

            Long count = ((Number) row[idx]).longValue();
            idx++;

            Double value = null;
            if (hasMetricValue && idx < row.length && row[idx] != null) {
                value = ((Number) row[idx]).doubleValue();
            }

            // For COUNT metric, value = count
            if ("COUNT".equalsIgnoreCase(request.getMetric())) {
                value = count.doubleValue();
            }

            if (value != null) {
                grandTotal += value;
            }

            results.add(AggregationResult.builder()
                    .groupValue(groupValue)
                    .value(value)
                    .count(count)
                    .build());
        }

        return AggregationResponse.builder()
                .entityId(entityId)
                .entityName(entityDef.getName())
                .metric(request.getMetric())
                .metricField(request.getMetricField())
                .groupByField(request.getGroupByField())
                .results(results)
                .total(grandTotal)
                .build();
    }

    private MetaFieldDefinition findFieldDef(String domainField, List<MetaFieldDefinition> fieldDefs) {
        for (MetaFieldDefinition fd : fieldDefs) {
            if (fd.getName().equals(domainField)) {
                return fd;
            }
        }
        return null;
    }
}
