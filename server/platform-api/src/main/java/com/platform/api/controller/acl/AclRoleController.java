package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.RoleCreateRequest;
import com.platform.model.dto.acl.RoleResponse;
import com.platform.service.acl.AclRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Role Management", description = "Admin operations for roles")
@PreAuthorize("hasRole('ADMIN')")
public class AclRoleController {

    private final AclRoleService roleService;

    @GetMapping
    @Operation(summary = "List all roles (paginated)")
    public ApiResponse<List<RoleResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "roleName") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Page<RoleResponse> result = roleService.findAll(page, size, sortBy, sortDir);
        return ApiResponse.success(result.getContent(),
                new ApiResponse.PaginationInfo(page, size, result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get role by ID")
    public ApiResponse<RoleResponse> get(@PathVariable Long id) {
        return ApiResponse.success(roleService.findById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new role")
    public ApiResponse<RoleResponse> create(@Valid @RequestBody RoleCreateRequest request) {
        return ApiResponse.success(roleService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a role")
    public ApiResponse<RoleResponse> update(@PathVariable Long id, @Valid @RequestBody RoleCreateRequest request) {
        return ApiResponse.success(roleService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Soft delete role")
    public void delete(@PathVariable Long id) {
        roleService.delete(id);
    }
}
