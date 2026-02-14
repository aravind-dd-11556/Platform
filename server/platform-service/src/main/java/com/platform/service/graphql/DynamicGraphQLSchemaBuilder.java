package com.platform.service.graphql;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.model.dto.meta.EntityDefinitionResponse;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.service.meta.MetaEntityDefinitionService;
import com.platform.service.meta.MetaFieldDefinitionService;
import graphql.Scalars;
import graphql.schema.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
@Slf4j
public class DynamicGraphQLSchemaBuilder {

    private final MetaEntityDefinitionService entityDefService;
    private final MetaFieldDefinitionService fieldDefService;
    private final MetaEntityDefinitionRepository entityDefRepository;
    private final GraphQLDataFetchers dataFetchers;
    private final GraphQLSubscriptionFetchers subscriptionFetchers;

    private final AtomicReference<GraphQLSchema> schemaRef = new AtomicReference<>();

    // Track entity name → entityId mapping for lookup resolution
    private final Map<String, Long> entityNameToIdMap = new LinkedHashMap<>();
    // Track entity name → field definitions for lookup resolution
    private final Map<Long, List<MetaFieldDefinition>> entityFieldDefsMap = new LinkedHashMap<>();

    // Pagination wrapper type
    private static final GraphQLObjectType PAGE_INFO_TYPE = GraphQLObjectType.newObject()
            .name("PageInfo")
            .field(GraphQLFieldDefinition.newFieldDefinition().name("page").type(Scalars.GraphQLInt))
            .field(GraphQLFieldDefinition.newFieldDefinition().name("pageSize").type(Scalars.GraphQLInt))
            .field(GraphQLFieldDefinition.newFieldDefinition().name("total").type(Scalars.GraphQLInt))
            .field(GraphQLFieldDefinition.newFieldDefinition().name("hasMore").type(Scalars.GraphQLBoolean))
            .build();

    // Filter condition input
    private static final GraphQLInputObjectType FILTER_CONDITION_INPUT = GraphQLInputObjectType.newInputObject()
            .name("FilterConditionInput")
            .field(GraphQLInputObjectField.newInputObjectField().name("field").type(GraphQLNonNull.nonNull(Scalars.GraphQLString)))
            .field(GraphQLInputObjectField.newInputObjectField().name("op").type(GraphQLNonNull.nonNull(Scalars.GraphQLString)))
            .field(GraphQLInputObjectField.newInputObjectField().name("value").type(Scalars.GraphQLString))
            .build();

    private static final GraphQLInputObjectType FILTER_INPUT = GraphQLInputObjectType.newInputObject()
            .name("FilterInput")
            .field(GraphQLInputObjectField.newInputObjectField().name("logic").type(Scalars.GraphQLString).defaultValueLiteral(graphql.language.StringValue.newStringValue("AND").build()))
            .field(GraphQLInputObjectField.newInputObjectField().name("conditions").type(GraphQLList.list(FILTER_CONDITION_INPUT)))
            .build();

    public GraphQLSchema getSchema() {
        GraphQLSchema schema = schemaRef.get();
        if (schema == null) {
            schema = buildSchema();
            schemaRef.set(schema);
        }
        return schema;
    }

    public void refreshSchema() {
        log.info("Refreshing GraphQL schema");
        schemaRef.set(buildSchema());
    }

    public GraphQLSchema buildSchema() {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Load all entity definitions
        var entityPage = entityDefService.findAll(0, 200, "name", "asc");
        List<EntityDefinitionResponse> entities = entityPage.getContent();

        if (entities.isEmpty()) {
            return buildMinimalSchema();
        }

        // First pass: collect entity name → type name → entityId mapping
        Map<Long, String> entityIdToTypeName = new LinkedHashMap<>();
        entityNameToIdMap.clear();
        entityFieldDefsMap.clear();
        for (EntityDefinitionResponse entity : entities) {
            String typeName = sanitizeTypeName(entity.getName());
            entityIdToTypeName.put(entity.getId(), typeName);
            entityNameToIdMap.put(typeName, entity.getId());
        }

        GraphQLObjectType.Builder queryBuilder = GraphQLObjectType.newObject().name("Query");
        GraphQLObjectType.Builder mutationBuilder = GraphQLObjectType.newObject().name("Mutation");
        GraphQLObjectType.Builder subscriptionBuilder = GraphQLObjectType.newObject().name("Subscription");
        GraphQLCodeRegistry.Builder codeRegistryBuilder = GraphQLCodeRegistry.newCodeRegistry();
        Set<GraphQLType> additionalTypes = new LinkedHashSet<>();

        for (EntityDefinitionResponse entity : entities) {
            try {
                List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entity.getId());
                entityFieldDefsMap.put(entity.getId(), fieldDefs);

                // Build entity record type (with _ref fields for LOOKUPs)
                String typeName = sanitizeTypeName(entity.getName());
                GraphQLObjectType recordType = buildRecordType(typeName, fieldDefs, entityIdToTypeName, codeRegistryBuilder);
                additionalTypes.add(recordType);

                // Build page result type for this entity
                GraphQLObjectType pageType = GraphQLObjectType.newObject()
                        .name(typeName + "Page")
                        .field(GraphQLFieldDefinition.newFieldDefinition()
                                .name("data").type(GraphQLList.list(GraphQLTypeReference.typeRef(typeName))))
                        .field(GraphQLFieldDefinition.newFieldDefinition()
                                .name("pageInfo").type(PAGE_INFO_TYPE))
                        .build();
                additionalTypes.add(pageType);

                // Query: list records
                queryBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name(typeName)
                        .type(pageType)
                        .argument(GraphQLArgument.newArgument().name("page").type(Scalars.GraphQLInt).defaultValueLiteral(graphql.language.IntValue.newIntValue(java.math.BigInteger.ZERO).build()))
                        .argument(GraphQLArgument.newArgument().name("size").type(Scalars.GraphQLInt).defaultValueLiteral(graphql.language.IntValue.newIntValue(java.math.BigInteger.valueOf(20)).build()))
                        .argument(GraphQLArgument.newArgument().name("sortBy").type(Scalars.GraphQLString))
                        .argument(GraphQLArgument.newArgument().name("sortDir").type(Scalars.GraphQLString))
                        .argument(GraphQLArgument.newArgument().name("filter").type(FILTER_INPUT))
                );
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Query", typeName),
                        dataFetchers.recordListFetcher(entity.getId()));

                // Query: get by ID
                queryBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name(typeName + "ById")
                        .type(recordType)
                        .argument(GraphQLArgument.newArgument().name("id").type(GraphQLNonNull.nonNull(Scalars.GraphQLID)))
                );
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Query", typeName + "ById"),
                        dataFetchers.recordByIdFetcher(entity.getId()));

                // Mutation: create
                mutationBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("create" + typeName)
                        .type(recordType)
                        .argument(GraphQLArgument.newArgument().name("input").type(GraphQLNonNull.nonNull(GraphQLTypeReference.typeRef("JSON"))))
                );
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Mutation", "create" + typeName),
                        dataFetchers.createRecordFetcher(entity.getId()));

                // Mutation: update
                mutationBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("update" + typeName)
                        .type(recordType)
                        .argument(GraphQLArgument.newArgument().name("id").type(GraphQLNonNull.nonNull(Scalars.GraphQLID)))
                        .argument(GraphQLArgument.newArgument().name("input").type(GraphQLNonNull.nonNull(GraphQLTypeReference.typeRef("JSON"))))
                );
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Mutation", "update" + typeName),
                        dataFetchers.updateRecordFetcher(entity.getId()));

                // Mutation: delete
                mutationBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("delete" + typeName)
                        .type(Scalars.GraphQLBoolean)
                        .argument(GraphQLArgument.newArgument().name("id").type(GraphQLNonNull.nonNull(Scalars.GraphQLID)))
                );
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Mutation", "delete" + typeName),
                        dataFetchers.deleteRecordFetcher(entity.getId()));

                // Subscription: onCreated, onUpdated, onDeleted
                subscriptionBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("on" + typeName + "Created").type(recordType));
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Subscription", "on" + typeName + "Created"),
                        subscriptionFetchers.onRecordCreated(entity.getId()));

                subscriptionBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("on" + typeName + "Updated").type(recordType));
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Subscription", "on" + typeName + "Updated"),
                        subscriptionFetchers.onRecordUpdated(entity.getId()));

                subscriptionBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("on" + typeName + "Deleted").type(recordType));
                codeRegistryBuilder.dataFetcher(
                        FieldCoordinates.coordinates("Subscription", "on" + typeName + "Deleted"),
                        subscriptionFetchers.onRecordDeleted(entity.getId()));

            } catch (Exception e) {
                log.warn("Failed to build GraphQL type for entity '{}': {}", entity.getName(), e.getMessage());
            }
        }

        // Add schema info query
        queryBuilder.field(GraphQLFieldDefinition.newFieldDefinition()
                .name("_entityNames")
                .type(GraphQLList.list(Scalars.GraphQLString))
        );
        codeRegistryBuilder.dataFetcher(
                FieldCoordinates.coordinates("Query", "_entityNames"),
                (DataFetcher<List<String>>) env -> entities.stream().map(EntityDefinitionResponse::getName).toList());

        additionalTypes.add(PAGE_INFO_TYPE);

        GraphQLSchema.Builder schemaBuilder = GraphQLSchema.newSchema()
                .query(queryBuilder.build())
                .mutation(mutationBuilder.build())
                .codeRegistry(codeRegistryBuilder.build())
                .additionalTypes(additionalTypes)
                .additionalType(jsonScalar());

        // Only add subscription type if there are subscription fields
        GraphQLObjectType subscriptionType = subscriptionBuilder.build();
        if (!subscriptionType.getFieldDefinitions().isEmpty()) {
            schemaBuilder.subscription(subscriptionType);
        }

        return schemaBuilder.build();
    }

    private GraphQLObjectType buildRecordType(String typeName, List<MetaFieldDefinition> fieldDefs,
                                               Map<Long, String> entityIdToTypeName,
                                               GraphQLCodeRegistry.Builder codeRegistryBuilder) {
        GraphQLObjectType.Builder builder = GraphQLObjectType.newObject().name(typeName);

        // System fields
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("id").type(Scalars.GraphQLID));
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("createdAt").type(Scalars.GraphQLString));
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("updatedAt").type(Scalars.GraphQLString));
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("createdBy").type(Scalars.GraphQLInt));
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("updatedBy").type(Scalars.GraphQLInt));
        builder.field(GraphQLFieldDefinition.newFieldDefinition().name("status").type(Scalars.GraphQLString));

        Set<String> addedFields = new HashSet<>(Set.of("id", "createdAt", "updatedAt", "createdBy", "updatedBy", "status"));

        for (MetaFieldDefinition fd : fieldDefs) {
            String fieldName = sanitizeFieldName(fd.getName());
            if (addedFields.contains(fieldName)) continue;
            addedFields.add(fieldName);

            GraphQLOutputType graphqlType = mapFieldType(fd.getFieldType());
            builder.field(GraphQLFieldDefinition.newFieldDefinition().name(fieldName).type(graphqlType));

            // For LOOKUP fields, add display field and nested _ref field
            if ("LOOKUP".equals(fd.getFieldType())) {
                String displayName = fieldName + "_display";
                if (!addedFields.contains(displayName)) {
                    builder.field(GraphQLFieldDefinition.newFieldDefinition().name(displayName).type(Scalars.GraphQLString));
                    addedFields.add(displayName);
                }

                // Add nested _ref field that resolves to the full related record
                Long lookupEntityId = fd.getLookupEntityId();
                if (lookupEntityId != null) {
                    String relatedTypeName = entityIdToTypeName.get(lookupEntityId);
                    if (relatedTypeName != null) {
                        String refFieldName = fieldName + "_ref";
                        if (!addedFields.contains(refFieldName)) {
                            builder.field(GraphQLFieldDefinition.newFieldDefinition()
                                    .name(refFieldName)
                                    .type(GraphQLTypeReference.typeRef(relatedTypeName)));
                            addedFields.add(refFieldName);

                            // Register lazy DataFetcher for nested resolution
                            codeRegistryBuilder.dataFetcher(
                                    FieldCoordinates.coordinates(typeName, refFieldName),
                                    dataFetchers.lookupRefFetcher(lookupEntityId, fieldName));
                        }
                    }
                }
            }
        }

        return builder.build();
    }

    private GraphQLOutputType mapFieldType(String fieldType) {
        if (fieldType == null) return Scalars.GraphQLString;
        return switch (fieldType) {
            case "NUMBER", "RATING", "LOOKUP" -> Scalars.GraphQLInt;
            case "DECIMAL", "PERCENT", "CURRENCY" -> Scalars.GraphQLFloat;
            case "CHECKBOX" -> Scalars.GraphQLBoolean;
            default -> Scalars.GraphQLString;
        };
    }

    private GraphQLSchema buildMinimalSchema() {
        GraphQLObjectType queryType = GraphQLObjectType.newObject()
                .name("Query")
                .field(GraphQLFieldDefinition.newFieldDefinition()
                        .name("_entityNames")
                        .type(GraphQLList.list(Scalars.GraphQLString))
                        .dataFetcher(env -> List.of()))
                .build();
        return GraphQLSchema.newSchema().query(queryType).build();
    }

    private String sanitizeTypeName(String name) {
        // GraphQL type names must match [_A-Za-z][_0-9A-Za-z]*
        String sanitized = name.replaceAll("[^a-zA-Z0-9_]", "_");
        if (!sanitized.isEmpty() && Character.isDigit(sanitized.charAt(0))) {
            sanitized = "_" + sanitized;
        }
        // Capitalize first letter
        if (!sanitized.isEmpty()) {
            sanitized = Character.toUpperCase(sanitized.charAt(0)) + sanitized.substring(1);
        }
        return sanitized;
    }

    private String sanitizeFieldName(String name) {
        if (name == null) return "unknown";
        String sanitized = name.replaceAll("[^a-zA-Z0-9_]", "_");
        if (!sanitized.isEmpty() && Character.isDigit(sanitized.charAt(0))) {
            sanitized = "_" + sanitized;
        }
        return sanitized;
    }

    static GraphQLScalarType jsonScalar() {
        return GraphQLScalarType.newScalar()
                .name("JSON")
                .description("A JSON scalar")
                .coercing(new Coercing<Object, Object>() {
                    @Override
                    public Object serialize(Object dataFetcherResult) {
                        return dataFetcherResult;
                    }

                    @Override
                    public Object parseValue(Object input) {
                        return input;
                    }

                    @Override
                    public Object parseLiteral(Object input) {
                        return parseLiteralValue(input);
                    }

                    @SuppressWarnings("unchecked")
                    private Object parseLiteralValue(Object input) {
                        if (input instanceof graphql.language.ObjectValue objectValue) {
                            Map<String, Object> map = new LinkedHashMap<>();
                            objectValue.getObjectFields().forEach(f ->
                                    map.put(f.getName(), parseLiteralValue(f.getValue())));
                            return map;
                        }
                        if (input instanceof graphql.language.ArrayValue arrayValue) {
                            return arrayValue.getValues().stream()
                                    .map(this::parseLiteralValue).toList();
                        }
                        if (input instanceof graphql.language.StringValue sv) return sv.getValue();
                        if (input instanceof graphql.language.IntValue iv) return iv.getValue().intValue();
                        if (input instanceof graphql.language.FloatValue fv) return fv.getValue().doubleValue();
                        if (input instanceof graphql.language.BooleanValue bv) return bv.isValue();
                        if (input instanceof graphql.language.NullValue) return null;
                        return input.toString();
                    }
                })
                .build();
    }
}
