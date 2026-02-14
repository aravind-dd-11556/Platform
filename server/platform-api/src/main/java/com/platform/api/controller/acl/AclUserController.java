package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.UserResponse;
import com.platform.model.dto.acl.UserUpdateRequest;
import com.platform.service.acl.AclUserService;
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
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "Admin operations for user accounts")
@PreAuthorize("hasRole('ADMIN')")
public class AclUserController {

    private final AclUserService userService;

    @GetMapping
    @Operation(summary = "List all users (paginated)")
    public ApiResponse<List<UserResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "username") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Page<UserResponse> result = userService.findAll(page, size, sortBy, sortDir);
        return ApiResponse.success(result.getContent(),
                new ApiResponse.PaginationInfo(page, size, result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user by ID")
    public ApiResponse<UserResponse> get(@PathVariable Long id) {
        return ApiResponse.success(userService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile")
    public ApiResponse<UserResponse> update(@PathVariable Long id,
                                            @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.success(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Soft delete user")
    public void delete(@PathVariable Long id) {
        userService.delete(id);
    }

    @PostMapping("/{userId}/roles/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Assign a role to a user")
    public void assignRole(@PathVariable Long userId, @PathVariable Long roleId) {
        userService.assignRole(userId, roleId);
    }

    @DeleteMapping("/{userId}/roles/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a role from a user")
    public void removeRole(@PathVariable Long userId, @PathVariable Long roleId) {
        userService.removeRole(userId, roleId);
    }
}
