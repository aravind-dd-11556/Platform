package com.platform.api.config;

import com.platform.service.graphql.DynamicGraphQLSchemaBuilder;
import graphql.GraphQL;
import graphql.schema.GraphQLSchema;
import org.springframework.boot.autoconfigure.graphql.GraphQlProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.execution.DefaultExecutionGraphQlService;
import org.springframework.graphql.execution.GraphQlSource;

@Configuration
@EnableConfigurationProperties(GraphQlProperties.class)
public class GraphQLSchemaConfig {

    @Bean
    public GraphQlSource graphQlSource(DynamicGraphQLSchemaBuilder schemaBuilder) {
        return new GraphQlSource() {
            @Override
            public GraphQLSchema schema() {
                return schemaBuilder.getSchema();
            }

            @Override
            public GraphQL graphQl() {
                return GraphQL.newGraphQL(schema()).build();
            }
        };
    }

    @Bean
    public ExecutionGraphQlService executionGraphQlService(GraphQlSource graphQlSource) {
        return new DefaultExecutionGraphQlService(graphQlSource);
    }
}
