package com.platform.api.controller.data;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.meta.ViewResponse;
import com.platform.service.data.RecordService;
import com.platform.service.data.SearchService;
import com.platform.service.meta.MetaViewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import java.util.Map;

@RestController
@RequestMapping("/api/v1/records/{entityId}")
@RequiredArgsConstructor
@Tag(name = "Records", description = "Dynamic CRUD for entity data")
public class RecordController {

    private final RecordService recordService;
    private final MetaViewService viewService;
    private final SearchService searchService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a record")
    public ApiResponse<Map<String, Object>> create(
            @PathVariable Long entityId,
            @RequestBody Map<String, Object> fields) {
        return ApiResponse.success(recordService.create(entityId, fields));
    }

    @GetMapping
    @Operation(summary = "List records with pagination, sorting, filtering, and search")
    public ApiResponse<List<Map<String, Object>>> findAll(
            @PathVariable Long entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String filter,
            @RequestParam(required = false) Long viewId,
            @RequestParam(required = false) String q) {
        Page<Map<String, Object>> result;

        // Full-text search: find matching record IDs then filter
        if (q != null && !q.isBlank()) {
            List<Long> matchingIds = searchService.searchRecordIds(entityId, q, 1000);
            if (matchingIds.isEmpty()) {
                return ApiResponse.success(List.of(),
                        new ApiResponse.PaginationInfo(0, size, 0, false));
            }
            result = recordService.findAllByIds(entityId, matchingIds, page, size, sortBy, sortDir);
        } else if (viewId != null) {
            ViewResponse view = viewService.findById(viewId);
            String effectiveSortBy = sortBy;
            String effectiveSortDir = sortDir;
            if (view.getSort() != null && !view.getSort().isEmpty()) {
                effectiveSortBy = view.getSort().get(0).getField();
                effectiveSortDir = view.getSort().get(0).getDir();
            }
            int effectiveSize = view.getRowsPerPage() != null ? view.getRowsPerPage().intValue() : size;
            result = recordService.findAllWithFilter(entityId, page, effectiveSize,
                    effectiveSortBy, effectiveSortDir, view.getFilter());
        } else {
            result = recordService.findAll(entityId, page, size, sortBy, sortDir, filter);
        }

        return ApiResponse.success(
                result.getContent(),
                new ApiResponse.PaginationInfo(
                        result.getNumber(), result.getSize(),
                        result.getTotalElements(), result.hasNext()));
    }

    @GetMapping("/{recordId}")
    @Operation(summary = "Get a record by ID")
    public ApiResponse<Map<String, Object>> findById(
            @PathVariable Long entityId,
            @PathVariable Long recordId) {
        return ApiResponse.success(recordService.findById(entityId, recordId));
    }

    @PutMapping("/{recordId}")
    @Operation(summary = "Update a record (partial)")
    public ApiResponse<Map<String, Object>> update(
            @PathVariable Long entityId,
            @PathVariable Long recordId,
            @RequestBody Map<String, Object> fields) {
        return ApiResponse.success(recordService.update(entityId, recordId, fields));
    }

    @DeleteMapping("/{recordId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a record (soft delete)")
    public void delete(
            @PathVariable Long entityId,
            @PathVariable Long recordId) {
        recordService.delete(entityId, recordId);
    }
}
