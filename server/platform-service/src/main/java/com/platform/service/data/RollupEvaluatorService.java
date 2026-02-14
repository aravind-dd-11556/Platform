package com.platform.service.data;

import com.platform.common.constants.StatusConstants;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaRelationship;
import com.platform.repository.data.DataEntityRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import com.platform.repository.meta.MetaRelationshipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Computes rollup summary aggregations from child records.
 * Supported functions: SUM, COUNT, MIN, MAX, AVG.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RollupEvaluatorService {

    private final DataEntityRepository dataEntityRepository;
    private final MetaRelationshipRepository relationshipRepository;
    private final MetaFieldDefinitionRepository fieldDefRepository;

    /**
     * Evaluates a rollup summary field for a given parent record.
     *
     * @param rollupField the ROLLUP_SUMMARY field definition
     * @param parentRecordId the parent record ID
     * @param tenantId current tenant
     * @return computed aggregate value, or null if computation fails
     */
    @Transactional(readOnly = true)
    public Object evaluate(MetaFieldDefinition rollupField, Long parentRecordId, Long tenantId) {
        try {
            Long relationshipId = rollupField.getRollupRelationshipId();
            String rollupFunction = rollupField.getRollupFunction();
            String rollupFieldName = rollupField.getRollupFieldName();

            if (relationshipId == null || rollupFunction == null || rollupFieldName == null) {
                return null;
            }

            // Load the relationship definition
            MetaRelationship relationship = relationshipRepository
                    .findByIdAndTenantIdAndStatusNot(relationshipId, tenantId, StatusConstants.DELETED)
                    .orElse(null);
            if (relationship == null) return null;

            // Determine child entity and FK field
            Long childEntityId = relationship.getTargetEntityId();
            String foreignKeyField = relationship.getForeignKeyField();
            if (childEntityId == null || foreignKeyField == null) return null;

            // Find the FK field's physical column on the child entity
            String fkColumn = resolveFieldColumn(tenantId, childEntityId, foreignKeyField);
            if (fkColumn == null) return null;

            // Find the rollup target field's physical column on the child entity
            String rollupColumn = resolveFieldColumn(tenantId, childEntityId, rollupFieldName);

            // Load all child records
            List<DataEntity> childRecords = dataEntityRepository
                    .findByTenantIdAndEntityIdAndStatusNot(tenantId, childEntityId, StatusConstants.DELETED);

            // Filter to children that reference this parent record
            List<DataEntity> matchingChildren = new ArrayList<>();
            for (DataEntity child : childRecords) {
                Object fkValue = readProperty(child, fkColumn);
                if (fkValue instanceof Number n && n.longValue() == parentRecordId) {
                    matchingChildren.add(child);
                }
            }

            // For COUNT, we don't need a rollup column
            if ("COUNT".equalsIgnoreCase(rollupFunction)) {
                return (long) matchingChildren.size();
            }

            if (rollupColumn == null) return null;

            // Extract numeric values from matching children
            List<Double> values = new ArrayList<>();
            for (DataEntity child : matchingChildren) {
                Object val = readProperty(child, rollupColumn);
                if (val instanceof Number n) {
                    values.add(n.doubleValue());
                } else if (val != null) {
                    try {
                        values.add(Double.parseDouble(val.toString()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            if (values.isEmpty()) return 0L;

            return switch (rollupFunction.toUpperCase()) {
                case "SUM" -> {
                    double sum = values.stream().mapToDouble(Double::doubleValue).sum();
                    yield sum == Math.floor(sum) ? (long) sum : sum;
                }
                case "MIN" -> {
                    double min = values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
                    yield min == Math.floor(min) ? (long) min : min;
                }
                case "MAX" -> {
                    double max = values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                    yield max == Math.floor(max) ? (long) max : max;
                }
                case "AVG" -> values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                default -> null;
            };
        } catch (Exception e) {
            log.debug("Rollup evaluation failed for field '{}': {}", rollupField.getName(), e.getMessage());
            return null;
        }
    }

    private String resolveFieldColumn(Long tenantId, Long entityId, String fieldName) {
        List<MetaFieldDefinition> fieldDefs = fieldDefRepository
                .findAllByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED);
        for (MetaFieldDefinition fd : fieldDefs) {
            if (fieldName.equals(fd.getName())) {
                return fd.getColumnName();
            }
        }
        return null;
    }

    private Object readProperty(DataEntity entity, String columnName) {
        try {
            BeanWrapper wrapper = new BeanWrapperImpl(entity);
            return wrapper.getPropertyValue(columnName);
        } catch (Exception e) {
            return null;
        }
    }
}
