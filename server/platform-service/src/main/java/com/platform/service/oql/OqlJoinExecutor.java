package com.platform.service.oql;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.model.dto.oql.OqlQueryResponse;
import com.platform.model.entity.MetaEntityDefinition;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.service.data.DynamicFieldMapper;
import com.platform.service.meta.MetaFieldDefinitionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
@Slf4j
public class OqlJoinExecutor {

    private static final Pattern COLUMN_PATTERN = Pattern.compile("^(text|bigint)(\\d{2})$");
    private static final Set<String> SYSTEM_FIELDS = Set.of("id", "createdAt", "updatedAt", "createdBy", "updatedBy", "status");

    private final EntityManager entityManager;
    private final MetaEntityDefinitionRepository entityDefRepo;
    private final MetaFieldDefinitionService fieldDefService;
    private final DynamicFieldMapper fieldMapper;

    @Transactional(readOnly = true)
    public OqlQueryResponse execute(OqlAst.SelectStatement ast) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Resolve FROM entity
        MetaEntityDefinition fromEntityDef = resolveEntity(ast.entityName(), tenantId);
        Long fromEntityId = fromEntityDef.getId();
        List<MetaFieldDefinition> fromFieldDefs = fieldDefService.getCachedFieldDefinitions(fromEntityId);

        // Build alias → entity info map
        // Table alias for SQL: "e0" for FROM, "e1", "e2"... for JOINs
        Map<String, EntityInfo> aliasMap = new LinkedHashMap<>();
        String fromAlias = ast.entityAlias() != null ? ast.entityAlias() : ast.entityName();
        aliasMap.put(fromAlias, new EntityInfo(fromEntityId, ast.entityName(), "e0", fromFieldDefs));

        // Resolve each JOIN entity
        List<OqlAst.JoinClause> joins = ast.joins() != null ? ast.joins() : List.of();
        for (int i = 0; i < joins.size(); i++) {
            OqlAst.JoinClause join = joins.get(i);
            MetaEntityDefinition joinEntityDef = resolveEntity(join.entityName(), tenantId);
            Long joinEntityId = joinEntityDef.getId();
            List<MetaFieldDefinition> joinFieldDefs = fieldDefService.getCachedFieldDefinitions(joinEntityId);
            aliasMap.put(join.alias(), new EntityInfo(joinEntityId, join.entityName(), "e" + (i + 1), joinFieldDefs));
        }

        // Build SQL
        Map<String, Object> params = new LinkedHashMap<>();
        List<SelectColumn> selectColumns = new ArrayList<>();

        // SELECT clause
        StringBuilder sql = new StringBuilder("SELECT ");
        if (ast.fields().contains("*")) {
            // Select all fields from all entities
            boolean first = true;
            for (Map.Entry<String, EntityInfo> entry : aliasMap.entrySet()) {
                String alias = entry.getKey();
                EntityInfo info = entry.getValue();
                // Add id
                if (!first) sql.append(", ");
                sql.append(info.tableAlias).append(".id AS ").append(alias).append("_id");
                selectColumns.add(new SelectColumn(alias + "_id", alias, "id"));
                first = false;
                // Add domain fields
                for (MetaFieldDefinition fd : info.fieldDefs) {
                    if (fd.getColumnName() == null) continue;
                    String dbCol = toDbColumn(fd.getColumnName());
                    if (dbCol == null) continue;
                    String colAlias = alias + "_" + fd.getName();
                    sql.append(", ").append(info.tableAlias).append(".").append(dbCol).append(" AS ").append(sanitizeAlias(colAlias));
                    selectColumns.add(new SelectColumn(colAlias, alias, fd.getName()));
                }
            }
        } else {
            boolean first = true;
            for (OqlAst.SelectField sf : ast.selectFields()) {
                if (sf.isAggregate()) continue; // aggregates not supported in JOIN queries
                String fieldRef = sf.fieldName();
                if (!first) sql.append(", ");
                first = false;
                appendFieldToSelect(sql, fieldRef, aliasMap, selectColumns);
            }
        }

        // FROM clause
        EntityInfo fromInfo = aliasMap.get(fromAlias);
        sql.append(" FROM data_entity ").append(fromInfo.tableAlias);

        // JOIN clauses
        for (OqlAst.JoinClause join : joins) {
            EntityInfo joinInfo = aliasMap.get(join.alias());
            String joinType = "LEFT JOIN".equals(join.joinType()) ? "LEFT JOIN" : "JOIN";
            sql.append(" ").append(joinType).append(" data_entity ").append(joinInfo.tableAlias);
            sql.append(" ON ");

            // ON clause: resolve both sides
            String leftSql = resolveFieldToSql(join.onLeftField(), aliasMap);
            String rightSql = resolveFieldToSql(join.onRightField(), aliasMap);
            sql.append(leftSql).append(" = ").append(rightSql);

            // Add tenant/entity/status constraints for joined table
            sql.append(" AND ").append(joinInfo.tableAlias).append(".tenant_id = :tenantId");
            sql.append(" AND ").append(joinInfo.tableAlias).append(".entity_id = :entityId_").append(joinInfo.tableAlias);
            sql.append(" AND ").append(joinInfo.tableAlias).append(".status != 'DELETED'");
            params.put("entityId_" + joinInfo.tableAlias, joinInfo.entityId);
        }

        // WHERE clause for FROM entity (tenant + entity + status)
        sql.append(" WHERE ").append(fromInfo.tableAlias).append(".tenant_id = :tenantId");
        sql.append(" AND ").append(fromInfo.tableAlias).append(".entity_id = :entityId_").append(fromInfo.tableAlias);
        sql.append(" AND ").append(fromInfo.tableAlias).append(".status != 'DELETED'");
        params.put("tenantId", tenantId);
        params.put("entityId_" + fromInfo.tableAlias, fromInfo.entityId);

        // User WHERE conditions
        if (ast.where() != null && !ast.where().conditions().isEmpty()) {
            List<OqlAst.Condition> conditions = ast.where().conditions();
            List<String> logicOps = ast.where().logicOperators();
            for (int i = 0; i < conditions.size(); i++) {
                String logic = (i == 0) ? " AND " :
                        (i - 1 < logicOps.size() && "OR".equals(logicOps.get(i - 1)) ? " OR " : " AND ");
                sql.append(logic);
                appendCondition(sql, conditions.get(i), aliasMap, params, i);
            }
        }

        // ORDER BY
        if (ast.orderBy() != null && !ast.orderBy().isEmpty()) {
            sql.append(" ORDER BY ");
            for (int i = 0; i < ast.orderBy().size(); i++) {
                if (i > 0) sql.append(", ");
                OqlAst.OrderByClause ob = ast.orderBy().get(i);
                sql.append(resolveFieldToSql(ob.field(), aliasMap));
                sql.append(" ").append("DESC".equalsIgnoreCase(ob.direction()) ? "DESC" : "ASC");
            }
        }

        // LIMIT / OFFSET
        int limit = ast.limit() != null ? ast.limit() : 20;
        int offset = ast.offset() != null ? ast.offset() : 0;
        sql.append(" LIMIT :lim OFFSET :off");
        params.put("lim", limit);
        params.put("off", offset);

        log.debug("OQL JOIN SQL: {}", sql);

        // Execute
        Query query = entityManager.createNativeQuery(sql.toString());
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }

        @SuppressWarnings("unchecked")
        List<?> rawRows = query.getResultList();

        // Map results
        List<Map<String, Object>> data = new ArrayList<>();
        for (Object rawRow : rawRows) {
            Object[] row = (rawRow instanceof Object[] arr) ? arr : new Object[]{rawRow};
            Map<String, Object> record = new LinkedHashMap<>();
            for (int i = 0; i < selectColumns.size() && i < row.length; i++) {
                SelectColumn col = selectColumns.get(i);
                // Use qualified name (alias.field) as key
                String key = col.entityAlias + "." + col.domainField;
                record.put(key, row[i]);
            }
            data.add(record);
        }

        return OqlQueryResponse.builder()
                .data(data)
                .entityId(fromEntityId)
                .entityName(ast.entityName())
                .total(data.size())
                .pageSize(limit)
                .build();
    }

    private MetaEntityDefinition resolveEntity(String entityName, Long tenantId) {
        return entityDefRepo
                .findByTenantIdAndText01AndStatusNot(tenantId, entityName, StatusConstants.DELETED)
                .orElseThrow(() -> new OqlParseException("Unknown entity: " + entityName));
    }

    private void appendFieldToSelect(StringBuilder sql, String fieldRef,
                                     Map<String, EntityInfo> aliasMap, List<SelectColumn> selectColumns) {
        String sqlCol = resolveFieldToSql(fieldRef, aliasMap);
        String[] parts = fieldRef.contains(".") ? fieldRef.split("\\.", 2) : new String[]{null, fieldRef};
        String alias = parts[0] != null ? parts[0] : aliasMap.keySet().iterator().next();
        String field = parts[1] != null ? parts[1] : fieldRef;
        String colAlias = sanitizeAlias(alias + "_" + field);
        sql.append(sqlCol).append(" AS ").append(colAlias);
        selectColumns.add(new SelectColumn(colAlias, alias, field));
    }

    private String resolveFieldToSql(String fieldRef, Map<String, EntityInfo> aliasMap) {
        String alias;
        String field;
        if (fieldRef.contains(".")) {
            String[] parts = fieldRef.split("\\.", 2);
            alias = parts[0];
            field = parts[1];
        } else {
            // Unqualified field — use FROM entity
            alias = aliasMap.keySet().iterator().next();
            field = fieldRef;
        }

        EntityInfo info = aliasMap.get(alias);
        if (info == null) {
            throw new OqlParseException("Unknown alias: " + alias);
        }

        // System fields
        String dbCol = resolveSystemField(field);
        if (dbCol != null) {
            return info.tableAlias + "." + dbCol;
        }

        // Domain field → physical column
        String physicalCol = fieldMapper.translateFilterField(field, info.fieldDefs);
        if (physicalCol == null) {
            throw new OqlParseException("Unknown field '" + field + "' in entity '" + info.entityName + "'");
        }
        String dbColumn = toDbColumn(physicalCol);
        if (dbColumn == null) {
            throw new OqlParseException("Cannot resolve column for field '" + field + "'");
        }
        return info.tableAlias + "." + dbColumn;
    }

    private void appendCondition(StringBuilder sql, OqlAst.Condition cond,
                                 Map<String, EntityInfo> aliasMap, Map<String, Object> params, int idx) {
        String fieldSql = resolveFieldToSql(cond.field(), aliasMap);
        String paramName = "p" + idx;

        if (cond.negated()) sql.append("NOT ");

        switch (cond.operator()) {
            case "EQUALS" -> {
                sql.append(fieldSql).append(" = :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "NOT_EQUALS" -> {
                sql.append(fieldSql).append(" != :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "GREATER_THAN" -> {
                sql.append(fieldSql).append(" > :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "LESS_THAN" -> {
                sql.append(fieldSql).append(" < :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "GREATER_THAN_OR_EQUAL" -> {
                sql.append(fieldSql).append(" >= :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "LESS_THAN_OR_EQUAL" -> {
                sql.append(fieldSql).append(" <= :").append(paramName);
                params.put(paramName, cond.value());
            }
            case "LIKE" -> {
                sql.append(fieldSql).append(" ILIKE :").append(paramName);
                params.put(paramName, "%" + cond.value() + "%");
            }
            case "IN" -> {
                if (cond.inValues() != null && !cond.inValues().isEmpty()) {
                    sql.append(fieldSql).append(" IN (");
                    for (int i = 0; i < cond.inValues().size(); i++) {
                        if (i > 0) sql.append(", ");
                        String inParam = paramName + "_" + i;
                        sql.append(":").append(inParam);
                        params.put(inParam, cond.inValues().get(i));
                    }
                    sql.append(")");
                }
            }
            case "IS_NULL" -> sql.append(fieldSql).append(" IS NULL");
            case "IS_NOT_NULL" -> sql.append(fieldSql).append(" IS NOT NULL");
            case "BETWEEN" -> {
                sql.append(fieldSql).append(" BETWEEN :").append(paramName).append("_lo AND :").append(paramName).append("_hi");
                params.put(paramName + "_lo", cond.value());
                params.put(paramName + "_hi", cond.value2());
            }
            default -> {
                sql.append(fieldSql).append(" = :").append(paramName);
                params.put(paramName, cond.value());
            }
        }
    }

    private static String resolveSystemField(String field) {
        return switch (field) {
            case "id" -> "id";
            case "createdAt" -> "created_at";
            case "updatedAt" -> "updated_at";
            case "createdBy" -> "created_by";
            case "updatedBy" -> "updated_by";
            case "status" -> "status";
            default -> null;
        };
    }

    private static String toDbColumn(String jpaProperty) {
        if (jpaProperty == null) return null;
        Matcher m = COLUMN_PATTERN.matcher(jpaProperty);
        if (m.matches()) {
            return m.group(1) + "_" + m.group(2);
        }
        return resolveSystemField(jpaProperty);
    }

    private static String sanitizeAlias(String alias) {
        return alias.replaceAll("[^a-zA-Z0-9_]", "_");
    }

    private record EntityInfo(Long entityId, String entityName, String tableAlias, List<MetaFieldDefinition> fieldDefs) {}
    private record SelectColumn(String sqlAlias, String entityAlias, String domainField) {}
}
