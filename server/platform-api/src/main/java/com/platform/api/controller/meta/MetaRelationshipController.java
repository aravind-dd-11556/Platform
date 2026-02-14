package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.meta.RelationshipCreateRequest;
import com.platform.model.dto.meta.RelationshipResponse;
import com.platform.model.dto.meta.RelationshipUpdateRequest;
import com.platform.service.meta.MetaRelationshipService;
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
@RequestMapping("/api/v1/meta/relationships")
@RequiredArgsConstructor
@Tag(name = "Meta - Relationships", description = "CRUD operations for entity relationships")
public class MetaRelationshipController {

    private final MetaRelationshipService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a relationship")
    public ApiResponse<RelationshipResponse> create(
            @Valid @RequestBody RelationshipCreateRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping
    @Operation(summary = "List all relationships")
    public ApiResponse<List<RelationshipResponse>> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Page<RelationshipResponse> result = service.findAll(page, size, sortBy, sortDir);
        return ApiResponse.success(
                result.getContent(),
                new ApiResponse.PaginationInfo(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a relationship by ID")
    public ApiResponse<RelationshipResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(service.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a relationship")
    public ApiResponse<RelationshipResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody RelationshipUpdateRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a relationship (soft delete)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
