package com.platform.api.controller.comment;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.comment.CommentCreateRequest;
import com.platform.model.dto.comment.CommentResponse;
import com.platform.model.dto.comment.CommentUpdateRequest;
import com.platform.service.comment.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/entities/{entityId}/records/{recordId}/comments")
@RequiredArgsConstructor
@Tag(name = "Comments", description = "Record comments and activity feed")
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a comment to a record")
    public ApiResponse<CommentResponse> create(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @Valid @RequestBody CommentCreateRequest request) {
        return ApiResponse.success(commentService.create(entityId, recordId, request));
    }

    @GetMapping
    @Operation(summary = "List comments for a record")
    public ApiResponse<Page<CommentResponse>> list(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(commentService.list(entityId, recordId, page, size));
    }

    @PutMapping("/{commentId}")
    @Operation(summary = "Update a comment")
    public ApiResponse<CommentResponse> update(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @PathVariable Long commentId,
            @Valid @RequestBody CommentUpdateRequest request) {
        return ApiResponse.success(commentService.update(commentId, request));
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a comment")
    public void delete(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @PathVariable Long commentId) {
        commentService.delete(commentId);
    }
}
