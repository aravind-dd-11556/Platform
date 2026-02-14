package com.platform.api.controller;

import com.platform.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@Tag(name = "Health", description = "Health check and system status")
@RestController
@RequestMapping("/api/v1")
public class HealthController {

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = Map.of(
                "status", "UP",
                "platform", "Universal SaaS Platform",
                "version", "1.0.0-SNAPSHOT",
                "timestamp", Instant.now().toString()
        );
        return ApiResponse.success(data);
    }
}
