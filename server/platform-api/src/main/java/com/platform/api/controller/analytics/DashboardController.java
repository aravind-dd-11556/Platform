package com.platform.api.controller.analytics;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.analytics.DashboardRequest;
import com.platform.model.dto.analytics.DashboardResponse;
import com.platform.service.analytics.DashboardDataService;
import com.platform.service.meta.MetaDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/meta/dashboards")
@RequiredArgsConstructor
@Tag(name = "Analytics - Dashboards", description = "Dashboard CRUD and data operations")
public class DashboardController {

    private final MetaDashboardService dashboardService;
    private final DashboardDataService dashboardDataService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a dashboard")
    public ApiResponse<DashboardResponse> create(@Valid @RequestBody DashboardRequest request) {
        return ApiResponse.success(dashboardService.create(request));
    }

    @GetMapping
    @Operation(summary = "List all dashboards")
    public ApiResponse<List<DashboardResponse>> findAll() {
        return ApiResponse.success(dashboardService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a dashboard by ID")
    public ApiResponse<DashboardResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(dashboardService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a dashboard")
    public ApiResponse<DashboardResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DashboardRequest request) {
        return ApiResponse.success(dashboardService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a dashboard (soft delete)")
    public void delete(@PathVariable Long id) {
        dashboardService.delete(id);
    }

    @PostMapping("/{id}/data")
    @Operation(summary = "Execute all widgets and return chart data")
    public ApiResponse<List<Map<String, Object>>> getDashboardData(@PathVariable Long id) {
        DashboardResponse dashboard = dashboardService.findById(id);
        List<Map<String, Object>> data = dashboardDataService.executeAllWidgets(dashboard.getWidgets());
        return ApiResponse.success(data);
    }
}
