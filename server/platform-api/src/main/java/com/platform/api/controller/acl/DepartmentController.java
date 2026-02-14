package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.department.*;
import com.platform.service.acl.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "Department hierarchy management")
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    @Operation(summary = "List all departments")
    public ApiResponse<List<DepartmentResponse>> list() {
        return ApiResponse.success(departmentService.listAll());
    }

    @GetMapping("/roots")
    @Operation(summary = "List root departments (no parent)")
    public ApiResponse<List<DepartmentResponse>> listRoots() {
        return ApiResponse.success(departmentService.listRoots());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get department by ID with children")
    public ApiResponse<DepartmentResponse> get(@PathVariable Long id) {
        return ApiResponse.success(departmentService.getById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create department")
    public ApiResponse<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.success(departmentService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update department")
    public ApiResponse<DepartmentResponse> update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return ApiResponse.success(departmentService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete department")
    public void delete(@PathVariable Long id) {
        departmentService.delete(id);
    }

    // --- Member management ---

    @GetMapping("/{id}/members")
    @Operation(summary = "List department members")
    public ApiResponse<List<DepartmentMemberResponse>> getMembers(@PathVariable Long id) {
        return ApiResponse.success(departmentService.getMembers(id));
    }

    @PostMapping("/{id}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add member to department")
    public ApiResponse<DepartmentMemberResponse> addMember(@PathVariable Long id, @Valid @RequestBody DepartmentMemberRequest request) {
        return ApiResponse.success(departmentService.addMember(id, request));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove member from department")
    public void removeMember(@PathVariable Long id, @PathVariable Long userId) {
        departmentService.removeMember(id, userId);
    }
}
