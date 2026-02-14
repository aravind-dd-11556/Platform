package com.platform.api.controller;

import com.platform.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "Developer", description = "Developer tools: API documentation, SDK downloads, API explorer")
@RestController
@RequestMapping("/api/v1/developer")
@RequiredArgsConstructor
@Slf4j
public class DeveloperController {

    private static final String SDK_DIR = "./generated-sdks";

    @Operation(
        summary = "Get API information",
        description = "Returns API version, available endpoints, and documentation links"
    )
    @GetMapping("/info")
    public ApiResponse<Map<String, Object>> getApiInfo() {
        Map<String, Object> info = new HashMap<>();
        info.put("name", "Platform API");
        info.put("version", "1.0.0");
        info.put("description", "Universal SaaS Platform REST API");
        info.put("documentation_url", "/swagger-ui.html");
        info.put("openapi_spec_url", "/v3/api-docs");
        info.put("graphql_endpoint", "/graphql");

        Map<String, String> sdks = new HashMap<>();
        sdks.put("typescript", "/api/v1/developer/sdks/typescript");
        sdks.put("python", "/api/v1/developer/sdks/python");
        sdks.put("java", "/api/v1/developer/sdks/java");
        sdks.put("csharp", "/api/v1/developer/sdks/csharp");
        info.put("sdk_downloads", sdks);

        return ApiResponse.success(info);
    }

    @Operation(
        summary = "Download SDK",
        description = "Download pre-generated client SDK for specified language (typescript, python, java, csharp)"
    )
    @GetMapping("/sdks/{language}")
    public ResponseEntity<Resource> downloadSdk(@PathVariable String language) {
        try {
            String fileName = language + "-sdk.zip";
            Path sdkPath = Paths.get(SDK_DIR, fileName);

            if (!Files.exists(sdkPath)) {
                log.warn("SDK not found: {}", fileName);
                return ResponseEntity.notFound().build();
            }

            File sdkFile = sdkPath.toFile();
            Resource resource = new FileSystemResource(sdkFile);

            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"");
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);

            return ResponseEntity.ok()
                .headers(headers)
                .contentLength(sdkFile.length())
                .body(resource);

        } catch (Exception e) {
            log.error("Failed to download SDK: {}", language, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @Operation(
        summary = "List available SDKs",
        description = "Returns list of available SDK languages with download URLs and file sizes"
    )
    @GetMapping("/sdks")
    public ApiResponse<Map<String, Object>> listSdks() {
        Map<String, Object> sdks = new HashMap<>();
        String[] languages = {"typescript", "python", "java", "csharp"};

        for (String lang : languages) {
            Map<String, Object> sdkInfo = new HashMap<>();
            String fileName = lang + "-sdk.zip";
            Path sdkPath = Paths.get(SDK_DIR, fileName);

            if (Files.exists(sdkPath)) {
                try {
                    long fileSize = Files.size(sdkPath);
                    sdkInfo.put("available", true);
                    sdkInfo.put("size_bytes", fileSize);
                    sdkInfo.put("size_mb", String.format("%.2f", fileSize / 1024.0 / 1024.0));
                    sdkInfo.put("download_url", "/api/v1/developer/sdks/" + lang);
                } catch (IOException e) {
                    log.warn("Error reading SDK file: {}", fileName, e);
                    sdkInfo.put("available", false);
                }
            } else {
                sdkInfo.put("available", false);
                sdkInfo.put("message", "SDK not generated. Run: ./scripts/generate-sdks.sh");
            }

            sdks.put(lang, sdkInfo);
        }

        return ApiResponse.success(sdks);
    }

    @Operation(
        summary = "Get API statistics",
        description = "Returns statistics about API usage, endpoints, and available features"
    )
    @GetMapping("/stats")
    public ApiResponse<Map<String, Object>> getApiStats() {
        Map<String, Object> stats = new HashMap<>();

        // API Features
        Map<String, Boolean> features = new HashMap<>();
        features.put("rest_api", true);
        features.put("graphql", true);
        features.put("oql", true);
        features.put("webhooks", true);
        features.put("real_time_search", true);
        features.put("field_level_security", true);
        features.put("record_level_security", true);
        features.put("workflows", true);
        features.put("analytics", true);
        features.put("documents", true);
        features.put("e_signatures", true);

        stats.put("features", features);
        stats.put("api_version", "1.0.0");
        stats.put("openapi_version", "3.0.1");

        return ApiResponse.success(stats);
    }
}
