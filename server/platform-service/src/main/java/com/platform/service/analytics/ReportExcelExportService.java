package com.platform.service.analytics;

import com.platform.model.dto.analytics.AggregationResult;
import com.platform.model.dto.analytics.ReportExecutionResponse;
import com.platform.service.meta.MetaReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportExcelExportService {

    private final MetaReportService reportService;

    public byte[] exportToExcel(Long reportId) {
        var reportDef = reportService.findById(reportId);
        ReportExecutionResponse result = reportService.execute(reportId, 0, 10000);

        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(reportDef.getName() != null ? reportDef.getName() : "Report");

            // Header style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            if ("TABULAR".equals(result.getReportType()) && result.getData() != null && !result.getData().isEmpty()) {
                writeTabularData(sheet, headerStyle, result.getData());
            } else if ("AGGREGATE".equals(result.getReportType()) && result.getAggregation() != null) {
                writeAggregateData(sheet, headerStyle, result.getAggregation().getResults());
            }

            workbook.write(baos);
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Excel export failed for report {}: {}", reportId, e.getMessage(), e);
            throw new com.platform.common.exception.PlatformException("Excel export failed: " + e.getMessage());
        }
    }

    private void writeTabularData(Sheet sheet, CellStyle headerStyle, List<Map<String, Object>> data) {
        List<String> headers = data.get(0).keySet().stream().toList();

        // Header row
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers.get(i));
            cell.setCellStyle(headerStyle);
        }

        // Data rows
        for (int rowIdx = 0; rowIdx < data.size(); rowIdx++) {
            Row row = sheet.createRow(rowIdx + 1);
            Map<String, Object> rowData = data.get(rowIdx);
            for (int colIdx = 0; colIdx < headers.size(); colIdx++) {
                Cell cell = row.createCell(colIdx);
                Object val = rowData.get(headers.get(colIdx));
                if (val instanceof Number num) {
                    cell.setCellValue(num.doubleValue());
                } else {
                    cell.setCellValue(val != null ? val.toString() : "");
                }
            }
        }

        // Auto-size columns (limit to avoid performance issues)
        for (int i = 0; i < Math.min(headers.size(), 20); i++) {
            sheet.autoSizeColumn(i);
        }
    }

    private void writeAggregateData(Sheet sheet, CellStyle headerStyle, List<AggregationResult> results) {
        // Header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Group", "Value", "Count"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // Data rows
        for (int i = 0; i < results.size(); i++) {
            Row row = sheet.createRow(i + 1);
            AggregationResult r = results.get(i);
            row.createCell(0).setCellValue(r.getGroupValue() != null ? r.getGroupValue() : "-");
            if (r.getValue() != null) {
                row.createCell(1).setCellValue(r.getValue());
            }
            if (r.getCount() != null) {
                row.createCell(2).setCellValue(r.getCount());
            }
        }

        for (int i = 0; i < 3; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
