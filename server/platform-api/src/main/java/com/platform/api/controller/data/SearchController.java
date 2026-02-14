package com.platform.api.controller.data;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.data.SearchResultPage;
import com.platform.service.data.SearchIndexService;
import com.platform.service.data.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Full-text search across records")
public class SearchController {

    private final SearchService searchService;
    private final SearchIndexService searchIndexService;

    @GetMapping
    @Operation(summary = "Search records globally or within an entity")
    public ApiResponse<SearchResultPage> search(
            @RequestParam String q,
            @RequestParam(required = false) Long entityId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        SearchResultPage result;
        if (entityId != null) {
            result = searchService.searchByEntity(entityId, q, page, size);
        } else {
            result = searchService.searchGlobal(q, page, size);
        }
        return ApiResponse.success(result);
    }

    @PostMapping("/reindex/{entityId}")
    @Operation(summary = "Rebuild search index for an entity")
    public ApiResponse<Integer> reindex(@PathVariable Long entityId) {
        int count = searchIndexService.reindexEntity(
                com.platform.common.context.TenantContext.getTenantIdOrDefault(), entityId);
        return ApiResponse.success(count);
    }
}
