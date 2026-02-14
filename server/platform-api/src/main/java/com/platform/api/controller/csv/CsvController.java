package com.platform.api.controller.csv;

import com.platform.common.response.ApiResponse;
import com.platform.service.csv.CsvImportExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/entities/{entityId}")
@RequiredArgsConstructor
@Tag(name = "CSV Import/Export", description = "Bulk data import and export via CSV")
public class CsvController {

    private final CsvImportExportService csvService;

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Import records from CSV file")
    public ApiResponse<Map<String, Object>> importCsv(
            @PathVariable Long entityId,
            @RequestParam("file") MultipartFile file) {
        Long jobId = csvService.startImport(entityId, file);
        return ApiResponse.success(Map.of("jobId", jobId, "status", "PROCESSING"));
    }

    @GetMapping("/import/{jobId}")
    @Operation(summary = "Get import job status")
    public ApiResponse<Map<String, Object>> getImportStatus(
            @PathVariable Long entityId,
            @PathVariable Long jobId) {
        return ApiResponse.success(csvService.getImportStatus(jobId));
    }

    @GetMapping("/export")
    @Operation(summary = "Export records as CSV")
    public ResponseEntity<byte[]> exportCsv(@PathVariable Long entityId) {
        byte[] csv = csvService.exportCsv(entityId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=entity_" + entityId + "_export.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/export/template")
    @Operation(summary = "Download CSV template with headers")
    public ResponseEntity<byte[]> exportTemplate(@PathVariable Long entityId) {
        byte[] csv = csvService.exportTemplate(entityId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=entity_" + entityId + "_template.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
