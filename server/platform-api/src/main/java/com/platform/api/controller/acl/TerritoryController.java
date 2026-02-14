package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.territory.*;
import com.platform.service.acl.TerritoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/territories")
@RequiredArgsConstructor
@Tag(name = "Territories", description = "Territory management for CRM/sales regions")
public class TerritoryController {

    private final TerritoryService territoryService;

    @GetMapping
    @Operation(summary = "List all territories")
    public ApiResponse<List<TerritoryResponse>> list() {
        return ApiResponse.success(territoryService.listAll());
    }

    @GetMapping("/roots")
    @Operation(summary = "List root territories (no parent)")
    public ApiResponse<List<TerritoryResponse>> listRoots() {
        return ApiResponse.success(territoryService.listRoots());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get territory by ID with children")
    public ApiResponse<TerritoryResponse> get(@PathVariable Long id) {
        return ApiResponse.success(territoryService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create territory")
    public ApiResponse<TerritoryResponse> create(@Valid @RequestBody TerritoryRequest request) {
        return ApiResponse.success(territoryService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update territory")
    public ApiResponse<TerritoryResponse> update(@PathVariable Long id, @Valid @RequestBody TerritoryRequest request) {
        return ApiResponse.success(territoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete territory")
    public void delete(@PathVariable Long id) {
        territoryService.delete(id);
    }

    // --- User assignment ---

    @GetMapping("/{id}/users")
    @Operation(summary = "List users assigned to territory")
    public ApiResponse<List<TerritoryUserResponse>> getUsers(@PathVariable Long id) {
        return ApiResponse.success(territoryService.getAssignedUsers(id));
    }

    @PostMapping("/{id}/users")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign user to territory")
    public ApiResponse<TerritoryUserResponse> assignUser(@PathVariable Long id, @Valid @RequestBody TerritoryUserRequest request) {
        return ApiResponse.success(territoryService.assignUser(id, request));
    }

    @DeleteMapping("/{id}/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove user from territory")
    public void removeUser(@PathVariable Long id, @PathVariable Long userId) {
        territoryService.removeUser(id, userId);
    }
}
