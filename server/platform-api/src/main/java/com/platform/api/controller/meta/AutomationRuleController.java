package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.workflow.RuleCreateRequest;
import com.platform.model.dto.workflow.RuleExecutionResponse;
import com.platform.model.dto.workflow.RuleResponse;
import com.platform.model.dto.workflow.RuleUpdateRequest;
import com.platform.service.workflow.AutomationRuleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/meta/rules")
@RequiredArgsConstructor
@Tag(name = "Meta - Automation Rules", description = "CRUD for automation rules")
public class AutomationRuleController {

    private final AutomationRuleService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an automation rule")
    public ApiResponse<RuleResponse> create(@Valid @RequestBody RuleCreateRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping
    @Operation(summary = "List all automation rules")
    public ApiResponse<List<RuleResponse>> findAll() {
        return ApiResponse.success(service.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an automation rule by ID")
    public ApiResponse<RuleResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(service.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an automation rule")
    public ApiResponse<RuleResponse> update(@PathVariable Long id,
                                            @Valid @RequestBody RuleUpdateRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an automation rule")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate an automation rule")
    public ApiResponse<RuleResponse> activate(@PathVariable Long id) {
        return ApiResponse.success(service.activate(id));
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate an automation rule")
    public ApiResponse<RuleResponse> deactivate(@PathVariable Long id) {
        return ApiResponse.success(service.deactivate(id));
    }

    @PostMapping("/{id}/execute")
    @Operation(summary = "Manually execute an automation rule against a record")
    public ApiResponse<RuleExecutionResponse> execute(@PathVariable Long id,
                                                      @RequestParam Long recordId) {
        return ApiResponse.success(service.executeManually(id, recordId));
    }

    @GetMapping("/{id}/executions")
    @Operation(summary = "Get execution history for an automation rule")
    public ApiResponse<List<RuleExecutionResponse>> getExecutions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<RuleExecutionResponse> result = service.getExecutionHistory(id, page, size);
        return ApiResponse.success(result.getContent(),
                new ApiResponse.PaginationInfo(page, size, result.getTotalElements(), result.hasNext()));
    }
}
