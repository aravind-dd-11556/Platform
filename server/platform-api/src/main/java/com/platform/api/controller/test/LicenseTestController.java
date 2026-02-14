package com.platform.api.controller.test;

import com.platform.common.annotation.RequireFeature;
import com.platform.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test controller to demonstrate @RequireFeature annotation and license enforcement.
 */
@RestController
@RequestMapping("/api/v1/test/license")
@Tag(name = "License Test", description = "Test endpoints for license enforcement")
public class LicenseTestController {

    @GetMapping("/advanced-analytics")
    @RequireFeature("ADVANCED_ANALYTICS")
    @Operation(summary = "Test endpoint that requires ADVANCED_ANALYTICS feature")
    public ApiResponse<String> testAdvancedAnalytics() {
        return ApiResponse.success("ADVANCED_ANALYTICS feature is enabled! This endpoint is accessible.");
    }

    @GetMapping("/custom-branding")
    @RequireFeature("customBranding")
    @Operation(summary = "Test endpoint that requires customBranding feature")
    public ApiResponse<String> testCustomBranding() {
        return ApiResponse.success("customBranding feature is enabled! This endpoint is accessible.");
    }

    @GetMapping("/public")
    @Operation(summary = "Public test endpoint (no license check)")
    public ApiResponse<String> testPublic() {
        return ApiResponse.success("This is a public endpoint, no license required.");
    }
}
