package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.meta.FieldDefinitionCreateRequest;
import com.platform.model.dto.meta.FieldDefinitionResponse;
import com.platform.model.dto.meta.FieldDefinitionUpdateRequest;
import com.platform.service.meta.MetaFieldDefinitionService;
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
@RequestMapping("/api/v1/meta/entities/{entityId}/fields")
@RequiredArgsConstructor
@Tag(name = "Meta - Field Definitions", description = "CRUD operations for field definitions")
public class MetaFieldDefinitionController {

    private final MetaFieldDefinitionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a field definition")
    public ApiResponse<FieldDefinitionResponse> create(
            @PathVariable Long entityId,
            @Valid @RequestBody FieldDefinitionCreateRequest request) {
        return ApiResponse.success(service.create(entityId, request));
    }

    @GetMapping
    @Operation(summary = "List all field definitions for an entity")
    public ApiResponse<List<FieldDefinitionResponse>> findAll(
            @PathVariable Long entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Page<FieldDefinitionResponse> result = service.findAll(entityId, page, size, sortBy, sortDir);
        return ApiResponse.success(
                result.getContent(),
                new ApiResponse.PaginationInfo(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a field definition by ID")
    public ApiResponse<FieldDefinitionResponse> findById(
            @PathVariable Long entityId,
            @PathVariable Long id) {
        return ApiResponse.success(service.findById(entityId, id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a field definition")
    public ApiResponse<FieldDefinitionResponse> update(
            @PathVariable Long entityId,
            @PathVariable Long id,
            @Valid @RequestBody FieldDefinitionUpdateRequest request) {
        return ApiResponse.success(service.update(entityId, id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a field definition (soft delete)")
    public void delete(
            @PathVariable Long entityId,
            @PathVariable Long id) {
        service.delete(entityId, id);
    }
}
