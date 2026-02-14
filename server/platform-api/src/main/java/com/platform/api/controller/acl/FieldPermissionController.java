package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.FieldPermissionRequest;
import com.platform.model.dto.acl.FieldPermissionResponse;
import com.platform.service.acl.FieldPermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/entities/{entityId}/field-permissions")
@RequiredArgsConstructor
@Tag(name = "Field Permissions", description = "Admin operations for field-level security")
@PreAuthorize("hasRole('ADMIN')")
public class FieldPermissionController {

    private final FieldPermissionService fieldPermissionService;

    @GetMapping
    @Operation(summary = "List all field permissions for an entity")
    public ApiResponse<List<FieldPermissionResponse>> list(@PathVariable Long entityId) {
        return ApiResponse.success(fieldPermissionService.getFieldPermissions(entityId));
    }

    @PutMapping
    @Operation(summary = "Bulk upsert field permissions")
    public ApiResponse<List<FieldPermissionResponse>> bulkUpsert(
            @PathVariable Long entityId,
            @Valid @RequestBody List<FieldPermissionRequest> requests) {
        return ApiResponse.success(fieldPermissionService.bulkUpsert(entityId, requests));
    }

    @DeleteMapping("/{fieldId}/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a field permission")
    public void delete(@PathVariable Long entityId,
                       @PathVariable Long fieldId,
                       @PathVariable Long roleId) {
        fieldPermissionService.deleteFieldPermission(entityId, fieldId, roleId);
    }
}
