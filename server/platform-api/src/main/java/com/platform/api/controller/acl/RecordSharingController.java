package com.platform.api.controller.acl;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.acl.RecordShareRequest;
import com.platform.model.dto.acl.RecordShareResponse;
import com.platform.service.acl.RecordSharingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/records/{entityId}/{recordId}/shares")
@RequiredArgsConstructor
@Tag(name = "Record Sharing", description = "Share records with users or roles")
public class RecordSharingController {

    private final RecordSharingService recordSharingService;

    @GetMapping
    @Operation(summary = "List all shares for a record")
    public ApiResponse<List<RecordShareResponse>> list(
            @PathVariable Long entityId,
            @PathVariable Long recordId) {
        return ApiResponse.success(recordSharingService.getRecordShares(entityId, recordId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Share a record with a user or role")
    public ApiResponse<RecordShareResponse> share(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @Valid @RequestBody RecordShareRequest request) {
        return ApiResponse.success(recordSharingService.shareRecord(entityId, recordId, request));
    }

    @DeleteMapping("/{shareId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove a share")
    public void unshare(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @PathVariable Long shareId) {
        recordSharingService.unshareRecord(entityId, recordId, shareId);
    }
}
