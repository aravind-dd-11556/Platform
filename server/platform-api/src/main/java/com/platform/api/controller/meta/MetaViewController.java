package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.meta.ViewCreateRequest;
import com.platform.model.dto.meta.ViewResponse;
import com.platform.model.dto.meta.ViewUpdateRequest;
import com.platform.service.meta.MetaViewService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/meta/views")
@RequiredArgsConstructor
@Tag(name = "Meta - Views", description = "CRUD operations for saved views")
public class MetaViewController {

    private final MetaViewService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a view")
    public ApiResponse<ViewResponse> create(@Valid @RequestBody ViewCreateRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping
    @Operation(summary = "List views for an entity")
    public ApiResponse<List<ViewResponse>> findAll(@RequestParam Long entityDefinitionId) {
        return ApiResponse.success(service.findAllForEntity(entityDefinitionId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a view by ID")
    public ApiResponse<ViewResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(service.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a view")
    public ApiResponse<ViewResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ViewUpdateRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a view (soft delete)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PutMapping("/{id}/default")
    @Operation(summary = "Set a view as the default for its entity")
    public ApiResponse<ViewResponse> setDefault(@PathVariable Long id) {
        return ApiResponse.success(service.setDefault(id));
    }
}
