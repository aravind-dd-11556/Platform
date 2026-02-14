package com.platform.service.data;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.ValidationException;
import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.model.entity.MetaRelationship;
import com.platform.repository.data.DataEntityRepository;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import com.platform.repository.meta.MetaRelationshipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LookupResolverService {

    private final DataEntityRepository dataEntityRepository;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final MetaFieldDefinitionRepository fieldDefRepository;
    private final MetaRelationshipRepository relationshipRepository;

    /**
     * Validates that all LOOKUP field values reference existing records.
     */
    @Transactional(readOnly = true)
    public void validateLookupValues(Map<String, Object> fields, List<MetaFieldDefinition> fieldDefs, Long tenantId) {
        List<String> errors = new ArrayList<>();

        for (MetaFieldDefinition fd : fieldDefs) {
            if (!"LOOKUP".equals(fd.getFieldType())) continue;

            Object value = fields.get(fd.getName());
            if (value == null) continue;

            Long targetRecordId;
            try {
                targetRecordId = value instanceof Number n ? n.longValue() : Long.parseLong(value.toString());
            } catch (NumberFormatException e) {
                errors.add("Field '" + fd.getName() + "' must be a valid record ID (number)");
                continue;
            }

            String lookupEntityName = fd.getLookupEntityName();
            if (lookupEntityName == null) continue;

            MetaEntityDefinition targetEntity = entityDefRepository
                    .findByTenantIdAndText01AndStatusNot(tenantId, lookupEntityName, StatusConstants.DELETED)
                    .orElse(null);

            if (targetEntity == null) {
                errors.add("Field '" + fd.getName() + "': lookup entity '" + lookupEntityName + "' not found");
                continue;
            }

            boolean exists = dataEntityRepository
                    .findByIdAndTenantIdAndEntityIdAndStatusNot(targetRecordId, tenantId, targetEntity.getId(), StatusConstants.DELETED)
                    .isPresent();

            if (!exists) {
                errors.add("Field '" + fd.getName() + "': record " + targetRecordId + " not found in entity '" + lookupEntityName + "'");
            }
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(String.join("; ", errors));
        }
    }

    /**
     * Resolves lookup display values for a list of records (batch strategy to avoid N+1).
     * Adds "{fieldName}_display" keys to each record map.
     */
    @Transactional(readOnly = true)
    public void resolveLookups(List<Map<String, Object>> records, List<MetaFieldDefinition> fieldDefs, Long tenantId) {
        // Find all LOOKUP fields
        List<MetaFieldDefinition> lookupFields = fieldDefs.stream()
                .filter(fd -> "LOOKUP".equals(fd.getFieldType()) && fd.getLookupEntityName() != null)
                .toList();

        if (lookupFields.isEmpty()) return;

        for (MetaFieldDefinition lookupField : lookupFields) {
            String lookupEntityName = lookupField.getLookupEntityName();
            String lookupFieldName = lookupField.getLookupFieldName();

            // Find target entity
            MetaEntityDefinition targetEntity = entityDefRepository
                    .findByTenantIdAndText01AndStatusNot(tenantId, lookupEntityName, StatusConstants.DELETED)
                    .orElse(null);
            if (targetEntity == null) continue;

            // Collect all unique target record IDs from all records
            Set<Long> targetIds = new LinkedHashSet<>();
            for (Map<String, Object> record : records) {
                Object val = record.get(lookupField.getName());
                if (val instanceof Number n) {
                    targetIds.add(n.longValue());
                }
            }
            if (targetIds.isEmpty()) continue;

            // Batch-query target records
            List<DataEntity> targetRecords = dataEntityRepository
                    .findByTenantIdAndEntityIdAndIdInAndStatusNot(tenantId, targetEntity.getId(), targetIds, StatusConstants.DELETED);

            // Find the display field's physical column on the target entity
            String displayColumn = resolveDisplayColumn(tenantId, targetEntity.getId(), lookupFieldName);

            // Build ID → display value map
            Map<Long, String> displayMap = new HashMap<>();
            for (DataEntity targetRecord : targetRecords) {
                String displayValue = readFieldValue(targetRecord, displayColumn);
                displayMap.put(targetRecord.getId(), displayValue);
            }

            // Enrich each record with the display value
            String displayKey = lookupField.getName() + "_display";
            for (Map<String, Object> record : records) {
                Object val = record.get(lookupField.getName());
                if (val instanceof Number n) {
                    String display = displayMap.get(n.longValue());
                    if (display != null) {
                        record.put(displayKey, display);
                    }
                }
            }
        }
    }

    private String resolveDisplayColumn(Long tenantId, Long entityId, String fieldName) {
        if (fieldName == null) return null;

        List<MetaFieldDefinition> targetFieldDefs = fieldDefRepository
                .findAllByTenantIdAndBigint02AndStatusNot(tenantId, entityId, StatusConstants.DELETED);

        for (MetaFieldDefinition fd : targetFieldDefs) {
            if (fieldName.equals(fd.getName())) {
                return fd.getColumnName();
            }
        }
        return null;
    }

    /**
     * Resolves a MIRROR field value for a specific record.
     * Follows the relationship's foreignKeyField (a LOOKUP on this record) to read a field from the related record.
     */
    @Transactional(readOnly = true)
    public Object resolveMirror(MetaFieldDefinition mirrorField, Map<String, Object> record,
                                 List<MetaFieldDefinition> fieldDefs, Long tenantId) {
        try {
            Long relationshipId = mirrorField.getMirrorRelationshipId();
            String mirrorFieldName = mirrorField.getMirrorFieldName();
            if (relationshipId == null || mirrorFieldName == null) return null;

            // Load the relationship
            MetaRelationship rel = relationshipRepository
                    .findByIdAndTenantIdAndStatusNot(relationshipId, tenantId, StatusConstants.DELETED)
                    .orElse(null);
            if (rel == null) return null;

            // The foreignKeyField on this entity holds the related record's ID
            String fkFieldName = rel.getForeignKeyField();
            if (fkFieldName == null) return null;

            // Get the target record ID from the FK field value
            Object fkValue = record.get(fkFieldName);
            if (!(fkValue instanceof Number n)) return null;
            Long targetRecordId = n.longValue();

            Long targetEntityId = rel.getTargetEntityId();
            if (targetEntityId == null) return null;

            // Load the target record
            DataEntity targetRecord = dataEntityRepository
                    .findByIdAndTenantIdAndEntityIdAndStatusNot(targetRecordId, tenantId, targetEntityId, StatusConstants.DELETED)
                    .orElse(null);
            if (targetRecord == null) return null;

            // Read the mirror field from the target record
            String targetColumn = resolveDisplayColumn(tenantId, targetEntityId, mirrorFieldName);
            return readFieldValue(targetRecord, targetColumn);
        } catch (Exception e) {
            log.debug("Mirror resolution failed for field '{}': {}", mirrorField.getName(), e.getMessage());
            return null;
        }
    }

    private String readFieldValue(DataEntity entity, String columnName) {
        if (columnName == null) return null;
        try {
            BeanWrapper wrapper = new BeanWrapperImpl(entity);
            Object value = wrapper.getPropertyValue(columnName);
            return value != null ? value.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
