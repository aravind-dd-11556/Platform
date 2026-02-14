package com.platform.api.controller.analytics;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.analytics.AggregationRequest;
import com.platform.model.dto.analytics.AggregationResponse;
import com.platform.service.analytics.AggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
@Tag(name = "Analytics - Aggregation", description = "Ad-hoc aggregation queries")
public class AggregationController {

    private final AggregationService aggregationService;

    @PostMapping("/aggregate")
    @Operation(summary = "Execute an ad-hoc aggregation query")
    public ApiResponse<AggregationResponse> aggregate(@Valid @RequestBody AggregationRequest request) {
        return ApiResponse.success(aggregationService.aggregate(request));
    }
}
