package com.platform.api.controller.analytics;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.analytics.ReportExecutionResponse;
import com.platform.model.dto.analytics.ReportRequest;
import com.platform.model.dto.analytics.ReportResponse;
import com.platform.service.analytics.ReportExcelExportService;
import com.platform.service.analytics.ReportPdfExportService;
import com.platform.service.meta.MetaReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/meta/reports")
@RequiredArgsConstructor
@Tag(name = "Analytics - Reports", description = "Report CRUD and execution")
public class ReportController {

    private final MetaReportService reportService;
    private final ReportPdfExportService pdfExportService;
    private final ReportExcelExportService excelExportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a report")
    public ApiResponse<ReportResponse> create(@Valid @RequestBody ReportRequest request) {
        return ApiResponse.success(reportService.create(request));
    }

    @GetMapping
    @Operation(summary = "List all reports")
    public ApiResponse<List<ReportResponse>> findAll() {
        return ApiResponse.success(reportService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a report by ID")
    public ApiResponse<ReportResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(reportService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a report")
    public ApiResponse<ReportResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ReportRequest request) {
        return ApiResponse.success(reportService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a report (soft delete)")
    public void delete(@PathVariable Long id) {
        reportService.delete(id);
    }

    @PostMapping("/{id}/execute")
    @Operation(summary = "Execute a report and return results")
    public ApiResponse<ReportExecutionResponse> execute(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ApiResponse.success(reportService.execute(id, page, size));
    }

    @PostMapping("/{id}/export/csv")
    @Operation(summary = "Export report results as CSV")
    public void exportCsv(@PathVariable Long id, HttpServletResponse response) throws IOException {
        ReportExecutionResponse result = reportService.execute(id, 0, 10000);

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"report_" + id + ".csv\"");

        PrintWriter writer = response.getWriter();

        if ("TABULAR".equals(result.getReportType()) && result.getData() != null && !result.getData().isEmpty()) {
            // Header row
            Map<String, Object> firstRow = result.getData().get(0);
            List<String> headers = firstRow.keySet().stream().toList();
            writer.println(String.join(",", headers));

            // Data rows
            for (Map<String, Object> row : result.getData()) {
                List<String> values = headers.stream()
                        .map(h -> escapeCsvValue(row.get(h)))
                        .toList();
                writer.println(String.join(",", values));
            }
        } else if ("AGGREGATE".equals(result.getReportType()) && result.getAggregation() != null) {
            writer.println("group,value,count");
            result.getAggregation().getResults().forEach(r ->
                    writer.println(escapeCsvValue(r.getGroupValue()) + "," +
                            (r.getValue() != null ? r.getValue() : "") + "," +
                            (r.getCount() != null ? r.getCount() : "")));
        }

        writer.flush();
    }

    @GetMapping("/{id}/export/pdf")
    @Operation(summary = "Export report as PDF")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] pdfBytes = pdfExportService.exportToPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping("/{id}/export/excel")
    @Operation(summary = "Export report as Excel")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long id) {
        byte[] excelBytes = excelExportService.exportToExcel(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"report_" + id + ".xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excelBytes);
    }

    private String escapeCsvValue(Object value) {
        if (value == null) return "";
        String str = value.toString();
        if (str.contains(",") || str.contains("\"") || str.contains("\n")) {
            return "\"" + str.replace("\"", "\"\"") + "\"";
        }
        return str;
    }
}
