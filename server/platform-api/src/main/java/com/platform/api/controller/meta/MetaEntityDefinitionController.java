package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.meta.EntityDefinitionCreateRequest;
import com.platform.model.dto.meta.EntityDefinitionResponse;
import com.platform.model.dto.meta.EntityDefinitionUpdateRequest;
import com.platform.service.meta.MetaEntityDefinitionService;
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
@RequestMapping("/api/v1/meta/entities")
@RequiredArgsConstructor
@Tag(name = "Meta - Entity Definitions", description = "CRUD operations for entity definitions")
public class MetaEntityDefinitionController {

    private final MetaEntityDefinitionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an entity definition")
    public ApiResponse<EntityDefinitionResponse> create(
            @Valid @RequestBody EntityDefinitionCreateRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping
    @Operation(summary = "List all entity definitions")
    public ApiResponse<List<EntityDefinitionResponse>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Page<EntityDefinitionResponse> result = service.findAll(page, size, sortBy, sortDir);
        return ApiResponse.success(
                result.getContent(),
                new ApiResponse.PaginationInfo(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an entity definition by ID")
    public ApiResponse<EntityDefinitionResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(service.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an entity definition")
    public ApiResponse<EntityDefinitionResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody EntityDefinitionUpdateRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an entity definition (soft delete)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
