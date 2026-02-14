package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.workflow.WorkflowCreateRequest;
import com.platform.model.dto.workflow.WorkflowResponse;
import com.platform.model.dto.workflow.WorkflowUpdateRequest;
import com.platform.service.workflow.WorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/meta/workflows")
@RequiredArgsConstructor
@Tag(name = "Meta - Workflows", description = "CRUD for workflows")
public class WorkflowController {

    private final WorkflowService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a workflow")
    public ApiResponse<WorkflowResponse> create(@Valid @RequestBody WorkflowCreateRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping
    @Operation(summary = "List all workflows")
    public ApiResponse<List<WorkflowResponse>> findAll() {
        return ApiResponse.success(service.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a workflow by ID")
    public ApiResponse<WorkflowResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(service.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a workflow")
    public ApiResponse<WorkflowResponse> update(@PathVariable Long id,
                                                @Valid @RequestBody WorkflowUpdateRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a workflow")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate a workflow")
    public ApiResponse<WorkflowResponse> activate(@PathVariable Long id) {
        return ApiResponse.success(service.activate(id));
    }

    @PostMapping("/{id}/deactivate")
    @Operation(summary = "Deactivate a workflow")
    public ApiResponse<WorkflowResponse> deactivate(@PathVariable Long id) {
        return ApiResponse.success(service.deactivate(id));
    }
}
