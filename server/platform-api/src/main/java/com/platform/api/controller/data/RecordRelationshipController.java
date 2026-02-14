package com.platform.api.controller.data;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.data.RecordLinkRequest;
import com.platform.model.dto.data.RelatedRecordResponse;
import com.platform.service.data.RecordRelationshipService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/records/{entityId}/{recordId}/relationships")
@RequiredArgsConstructor
@Tag(name = "Record Relationships", description = "Link and unlink records (M2M relationships)")
public class RecordRelationshipController {

    private final RecordRelationshipService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Link two records")
    public ApiResponse<RelatedRecordResponse> linkRecords(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @Valid @RequestBody RecordLinkRequest request) {
        return ApiResponse.success(service.linkRecords(entityId, recordId, request));
    }

    @GetMapping
    @Operation(summary = "Get related records")
    public ApiResponse<List<RelatedRecordResponse>> getRelatedRecords(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<RelatedRecordResponse> result = service.getRelatedRecords(entityId, recordId, page, size);
        return ApiResponse.success(
                result.getContent(),
                new ApiResponse.PaginationInfo(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.hasNext()));
    }

    @DeleteMapping("/{targetEntityId}/{targetRecordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Unlink two records")
    public void unlinkRecords(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @PathVariable Long targetEntityId,
            @PathVariable Long targetRecordId) {
        service.unlinkRecords(entityId, recordId, targetEntityId, targetRecordId);
    }
}
