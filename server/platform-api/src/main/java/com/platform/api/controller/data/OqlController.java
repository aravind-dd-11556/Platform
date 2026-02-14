package com.platform.api.controller.data;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.oql.*;
import com.platform.service.oql.OqlExecutor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/v1/query")
@RequiredArgsConstructor
@Tag(name = "OQL", description = "Object Query Language API")
public class OqlController {

    private final OqlExecutor oqlExecutor;

    @PostMapping
    @Operation(summary = "Execute an OQL query")
    public ApiResponse<OqlQueryResponse> execute(@Valid @RequestBody OqlQueryRequest request) {
        OqlQueryResponse response = oqlExecutor.execute(request.getQuery());
        return ApiResponse.success(response);
    }

    @PostMapping("/batch")
    @Operation(summary = "Execute multiple OQL queries")
    public ApiResponse<List<OqlQueryResponse>> executeBatch(@Valid @RequestBody OqlBatchRequest request) {
        List<OqlQueryResponse> results = new ArrayList<>();
        for (String query : request.getQueries()) {
            results.add(oqlExecutor.execute(query));
        }
        return ApiResponse.success(results);
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate OQL query syntax")
    public ApiResponse<OqlValidationResult> validate(@Valid @RequestBody OqlQueryRequest request) {
        OqlValidationResult result = oqlExecutor.validate(request.getQuery());
        return ApiResponse.success(result);
    }

    @PostMapping("/explain")
    @Operation(summary = "Explain OQL query execution plan")
    public ApiResponse<OqlExplainResult> explain(@Valid @RequestBody OqlQueryRequest request) {
        OqlExplainResult result = oqlExecutor.explain(request.getQuery());
        return ApiResponse.success(result);
    }
}
