package com.platform.service.data;

import com.platform.model.entity.DataEntity;
import com.platform.model.entity.MetaFieldDefinition;
import org.springframework.beans.BeanWrapper;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class DynamicFieldMapper {

    public void mapToEntity(Map<String, Object> fields, List<MetaFieldDefinition> fieldDefs, DataEntity entity) {
        Map<String, MetaFieldDefinition> fieldMap = buildFieldMap(fieldDefs);
        BeanWrapper wrapper = new BeanWrapperImpl(entity);

        for (Map.Entry<String, Object> entry : fields.entrySet()) {
            MetaFieldDefinition fieldDef = fieldMap.get(entry.getKey());
            if (fieldDef == null || fieldDef.getColumnName() == null) {
                continue;
            }

            String columnName = fieldDef.getColumnName();
            Object value = entry.getValue();

            if (columnName.startsWith("bigint")) {
                wrapper.setPropertyValue(columnName, convertToBigint(value, fieldDef));
            } else {
                wrapper.setPropertyValue(columnName, value != null ? value.toString() : null);
            }
        }
    }

    public Map<String, Object> mapToResponse(DataEntity entity, List<MetaFieldDefinition> fieldDefs) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", entity.getId());

        BeanWrapper wrapper = new BeanWrapperImpl(entity);

        for (MetaFieldDefinition fieldDef : fieldDefs) {
            if (fieldDef.getColumnName() == null) {
                continue;
            }

            String columnName = fieldDef.getColumnName();
            Object rawValue = wrapper.getPropertyValue(columnName);

            if (rawValue != null) {
                if (columnName.startsWith("bigint")) {
                    result.put(fieldDef.getName(), convertFromBigint((Long) rawValue, fieldDef));
                } else {
                    result.put(fieldDef.getName(), rawValue);
                }
            }
        }

        result.put("createdAt", entity.getCreatedAt() != null ? entity.getCreatedAt().toString() : null);
        result.put("updatedAt", entity.getUpdatedAt() != null ? entity.getUpdatedAt().toString() : null);
        result.put("createdBy", entity.getCreatedBy());
        result.put("updatedBy", entity.getUpdatedBy());
        result.put("version", entity.getVersion());

        return result;
    }

    public String readColumnValue(DataEntity entity, String columnName) {
        BeanWrapper wrapper = new BeanWrapperImpl(entity);
        Object value = wrapper.getPropertyValue(columnName);
        return value != null ? value.toString() : null;
    }

    public String translateSortField(String domainField, List<MetaFieldDefinition> fieldDefs) {
        if ("id".equals(domainField) || "createdAt".equals(domainField) || "updatedAt".equals(domainField)) {
            return domainField;
        }
        for (MetaFieldDefinition fieldDef : fieldDefs) {
            if (fieldDef.getName().equals(domainField) && fieldDef.getColumnName() != null) {
                return fieldDef.getColumnName();
            }
        }
        return "id";
    }

    public String translateFilterField(String domainField, List<MetaFieldDefinition> fieldDefs) {
        for (MetaFieldDefinition fieldDef : fieldDefs) {
            if (fieldDef.getName().equals(domainField) && fieldDef.getColumnName() != null) {
                return fieldDef.getColumnName();
            }
        }
        return null;
    }

    private Map<String, MetaFieldDefinition> buildFieldMap(List<MetaFieldDefinition> fieldDefs) {
        Map<String, MetaFieldDefinition> map = new LinkedHashMap<>();
        for (MetaFieldDefinition fieldDef : fieldDefs) {
            map.put(fieldDef.getName(), fieldDef);
        }
        return map;
    }

    private Long convertToBigint(Object value, MetaFieldDefinition fieldDef) {
        if (value == null) {
            return null;
        }
        String fieldType = fieldDef.getFieldType();
        if ("CHECKBOX".equals(fieldType)) {
            if (value instanceof Boolean b) {
                return b ? 1L : 0L;
            }
            return "true".equalsIgnoreCase(value.toString()) ? 1L : 0L;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(value.toString());
    }

    private Object convertFromBigint(Long value, MetaFieldDefinition fieldDef) {
        String fieldType = fieldDef.getFieldType();
        if ("CHECKBOX".equals(fieldType)) {
            return value == 1L;
        }
        return value;
    }
}
