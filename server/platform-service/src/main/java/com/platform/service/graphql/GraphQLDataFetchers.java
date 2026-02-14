package com.platform.service.graphql;

import com.platform.model.dto.meta.FilterCondition;
import com.platform.model.dto.meta.FilterConfig;
import com.platform.service.data.RecordService;
import graphql.schema.DataFetcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class GraphQLDataFetchers {

    private final RecordService recordService;

    public DataFetcher<Map<String, Object>> recordListFetcher(Long entityId) {
        return env -> {
            int page = env.getArgumentOrDefault("page", 0);
            int size = env.getArgumentOrDefault("size", 20);
            String sortBy = env.getArgumentOrDefault("sortBy", "id");
            String sortDir = env.getArgumentOrDefault("sortDir", "asc");

            Map<String, Object> filterArg = env.getArgument("filter");
            FilterConfig filterConfig = parseFilterInput(filterArg);

            Page<Map<String, Object>> result;
            if (filterConfig != null && filterConfig.getConditions() != null && !filterConfig.getConditions().isEmpty()) {
                result = recordService.findAllWithFilter(entityId, page, size, sortBy, sortDir, filterConfig);
            } else {
                result = recordService.findAll(entityId, page, size, sortBy, sortDir, null);
            }

            Map<String, Object> pageResult = new LinkedHashMap<>();
            pageResult.put("data", result.getContent());
            pageResult.put("pageInfo", Map.of(
                    "page", result.getNumber(),
                    "pageSize", result.getSize(),
                    "total", result.getTotalElements(),
                    "hasMore", result.hasNext()
            ));
            return pageResult;
        };
    }

    public DataFetcher<Map<String, Object>> recordByIdFetcher(Long entityId) {
        return env -> {
            String idStr = env.getArgument("id");
            Long recordId = Long.parseLong(idStr);
            return recordService.findById(entityId, recordId);
        };
    }

    @SuppressWarnings("unchecked")
    public DataFetcher<Map<String, Object>> createRecordFetcher(Long entityId) {
        return env -> {
            Object input = env.getArgument("input");
            Map<String, Object> fields;
            if (input instanceof Map) {
                fields = (Map<String, Object>) input;
            } else {
                throw new IllegalArgumentException("input must be a JSON object");
            }
            return recordService.create(entityId, fields);
        };
    }

    @SuppressWarnings("unchecked")
    public DataFetcher<Map<String, Object>> updateRecordFetcher(Long entityId) {
        return env -> {
            String idStr = env.getArgument("id");
            Long recordId = Long.parseLong(idStr);
            Object input = env.getArgument("input");
            Map<String, Object> fields;
            if (input instanceof Map) {
                fields = (Map<String, Object>) input;
            } else {
                throw new IllegalArgumentException("input must be a JSON object");
            }
            return recordService.update(entityId, recordId, fields);
        };
    }

    public DataFetcher<Boolean> deleteRecordFetcher(Long entityId) {
        return env -> {
            String idStr = env.getArgument("id");
            Long recordId = Long.parseLong(idStr);
            recordService.delete(entityId, recordId);
            return true;
        };
    }

    /**
     * Lazily resolves a LOOKUP field to the full related record.
     * Reads the LOOKUP ID from the parent record map and fetches the related entity.
     * Depth-limited to 3 levels to prevent infinite recursion.
     */
    @SuppressWarnings("unchecked")
    public DataFetcher<Map<String, Object>> lookupRefFetcher(Long relatedEntityId, String lookupFieldName) {
        return env -> {
            // Depth guard: stop resolving after 3 levels
            if (env.getExecutionStepInfo().getPath().getLevel() > 6) {
                return null;
            }

            Object source = env.getSource();
            if (!(source instanceof Map)) return null;

            Map<String, Object> parentRecord = (Map<String, Object>) source;
            Object lookupValue = parentRecord.get(lookupFieldName);
            if (lookupValue == null) return null;

            Long recordId;
            if (lookupValue instanceof Number n) {
                recordId = n.longValue();
            } else {
                try {
                    recordId = Long.parseLong(lookupValue.toString());
                } catch (NumberFormatException e) {
                    return null;
                }
            }

            if (recordId <= 0) return null;

            try {
                return recordService.findById(relatedEntityId, recordId);
            } catch (Exception e) {
                log.debug("Failed to resolve lookup ref: entityId={}, recordId={}: {}",
                        relatedEntityId, recordId, e.getMessage());
                return null;
            }
        };
    }

    @SuppressWarnings("unchecked")
    private FilterConfig parseFilterInput(Map<String, Object> filterArg) {
        if (filterArg == null) return null;

        String logic = (String) filterArg.getOrDefault("logic", "AND");
        List<Map<String, Object>> conditionsList = (List<Map<String, Object>>) filterArg.get("conditions");

        if (conditionsList == null || conditionsList.isEmpty()) return null;

        List<FilterCondition> conditions = new ArrayList<>();
        for (Map<String, Object> c : conditionsList) {
            conditions.add(FilterCondition.builder()
                    .field((String) c.get("field"))
                    .op((String) c.get("op"))
                    .value((String) c.get("value"))
                    .build());
        }

        return FilterConfig.builder().logic(logic).conditions(conditions).build();
    }
}
