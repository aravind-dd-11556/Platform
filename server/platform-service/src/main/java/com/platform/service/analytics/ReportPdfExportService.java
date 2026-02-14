package com.platform.service.analytics;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.platform.model.dto.analytics.AggregationResult;
import com.platform.model.dto.analytics.ReportExecutionResponse;
import com.platform.service.meta.MetaReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportPdfExportService {

    private final MetaReportService reportService;

    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 16, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
    private static final Font CELL_FONT = new Font(Font.HELVETICA, 9);

    public byte[] exportToPdf(Long reportId) {
        var reportDef = reportService.findById(reportId);
        ReportExecutionResponse result = reportService.execute(reportId, 0, 10000);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(document, baos);
            document.open();

            // Title
            Paragraph title = new Paragraph(reportDef.getName(), TITLE_FONT);
            title.setSpacingAfter(10f);
            document.add(title);

            if (reportDef.getDescription() != null) {
                Paragraph desc = new Paragraph(reportDef.getDescription(), CELL_FONT);
                desc.setSpacingAfter(15f);
                document.add(desc);
            }

            if ("TABULAR".equals(result.getReportType()) && result.getData() != null && !result.getData().isEmpty()) {
                renderTabularTable(document, result.getData());
            } else if ("AGGREGATE".equals(result.getReportType()) && result.getAggregation() != null) {
                renderAggregateTable(document, result.getAggregation().getResults());
            } else {
                document.add(new Paragraph("No data available.", CELL_FONT));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("PDF export failed for report {}: {}", reportId, e.getMessage(), e);
            throw new com.platform.common.exception.PlatformException("PDF export failed: " + e.getMessage());
        }
    }

    private void renderTabularTable(Document document, List<Map<String, Object>> data) throws DocumentException {
        List<String> headers = data.get(0).keySet().stream().toList();
        PdfPTable table = new PdfPTable(headers.size());
        table.setWidthPercentage(100);

        // Header row
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, HEADER_FONT));
            cell.setBackgroundColor(new Color(41, 128, 185));
            cell.setPadding(5f);
            table.addCell(cell);
        }

        // Data rows
        for (Map<String, Object> row : data) {
            for (String header : headers) {
                Object val = row.get(header);
                PdfPCell cell = new PdfPCell(new Phrase(val != null ? val.toString() : "", CELL_FONT));
                cell.setPadding(4f);
                table.addCell(cell);
            }
        }

        document.add(table);
    }

    private void renderAggregateTable(Document document, List<AggregationResult> results) throws DocumentException {
        PdfPTable table = new PdfPTable(3);
        table.setWidthPercentage(80);

        // Header
        for (String h : new String[]{"Group", "Value", "Count"}) {
            PdfPCell cell = new PdfPCell(new Phrase(h, HEADER_FONT));
            cell.setBackgroundColor(new Color(41, 128, 185));
            cell.setPadding(5f);
            table.addCell(cell);
        }

        // Data
        for (AggregationResult r : results) {
            table.addCell(new PdfPCell(new Phrase(r.getGroupValue() != null ? r.getGroupValue() : "-", CELL_FONT)));
            table.addCell(new PdfPCell(new Phrase(r.getValue() != null ? r.getValue().toString() : "", CELL_FONT)));
            table.addCell(new PdfPCell(new Phrase(r.getCount() != null ? r.getCount().toString() : "", CELL_FONT)));
        }

        document.add(table);
    }
}
