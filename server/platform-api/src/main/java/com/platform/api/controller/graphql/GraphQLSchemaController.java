package com.platform.api.controller.graphql;

import com.platform.common.response.ApiResponse;
import com.platform.service.graphql.DynamicGraphQLSchemaBuilder;
import graphql.schema.idl.SchemaPrinter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/graphql")
@RequiredArgsConstructor
@Tag(name = "GraphQL", description = "GraphQL schema management")
public class GraphQLSchemaController {

    private final DynamicGraphQLSchemaBuilder schemaBuilder;

    @GetMapping("/schema")
    @Operation(summary = "Get the current GraphQL SDL schema")
    public ApiResponse<String> getSchema() {
        SchemaPrinter printer = new SchemaPrinter(SchemaPrinter.Options.defaultOptions()
                .includeDirectives(false)
                .includeSchemaDefinition(true));
        String sdl = printer.print(schemaBuilder.getSchema());
        return ApiResponse.success(sdl);
    }

    @PostMapping("/refresh-schema")
    @Operation(summary = "Refresh the dynamic GraphQL schema")
    public ApiResponse<String> refreshSchema() {
        schemaBuilder.refreshSchema();
        return ApiResponse.success("Schema refreshed");
    }
}
