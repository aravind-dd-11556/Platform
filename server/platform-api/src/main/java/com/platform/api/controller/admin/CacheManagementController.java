package com.platform.api.controller.admin;

import com.platform.common.response.ApiResponse;
import com.platform.service.admin.CacheManagementService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Cache Management", description = "Cache statistics and eviction (admin only)")
@RestController
@RequestMapping("/api/v1/admin/cache")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CacheManagementController {

    private final CacheManagementService cacheManagementService;

    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getCacheStats() {
        return ApiResponse.success(cacheManagementService.getCacheStats());
    }

    @PostMapping("/evict/{cacheName}")
    public ApiResponse<String> evictCache(@PathVariable String cacheName) {
        cacheManagementService.evictCache(cacheName);
        return ApiResponse.success("Cache '" + cacheName + "' evicted successfully");
    }

    @PostMapping("/evict-all")
    public ApiResponse<String> evictAllCaches() {
        cacheManagementService.evictAllCaches();
        return ApiResponse.success("All caches evicted successfully");
    }
}
