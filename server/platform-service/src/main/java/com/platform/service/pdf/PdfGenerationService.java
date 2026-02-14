package com.platform.service.pdf;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.platform.common.exception.PlatformException;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.service.data.RecordService;
import com.platform.service.meta.MetaFieldDefinitionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class PdfGenerationService {

    private final RecordService recordService;
    private final MetaFieldDefinitionService fieldDefService;

    private static final Set<String> COMPUTED_TYPES = Set.of("FORMULA", "ROLLUP_SUMMARY", "MIRROR", "AUTO_NUMBER");
    private static final Font TITLE_FONT = new Font(Font.HELVETICA, 16, Font.BOLD);
    private static final Font HEADER_FONT = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
    private static final Font LABEL_FONT = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Font VALUE_FONT = new Font(Font.HELVETICA, 10, Font.NORMAL);
    private static final Color HEADER_BG = new Color(66, 133, 244);

    /**
     * Generate a PDF for a single record (field label: value pairs).
     */
    @Transactional(readOnly = true)
    public byte[] generateRecordPdf(Long entityId, Long recordId) {
        Map<String, Object> record = recordService.findById(entityId, recordId);
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 40, 40, 40, 40);
            PdfWriter.getInstance(document, baos);
            document.open();

            // Title
            Paragraph title = new Paragraph("Record #" + recordId, TITLE_FONT);
            title.setSpacingAfter(20);
            document.add(title);

            // Field-value table (2 columns: label, value)
            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{35, 65});

            for (MetaFieldDefinition fd : fieldDefs) {
                String name = fd.getName();
                String label = fd.getLabel() != null ? fd.getLabel() : name;
                Object value = record.get(name);

                PdfPCell labelCell = new PdfPCell(new Phrase(label, LABEL_FONT));
                labelCell.setPadding(6);
                labelCell.setBackgroundColor(new Color(245, 245, 245));
                table.addCell(labelCell);

                PdfPCell valueCell = new PdfPCell(new Phrase(
                        value != null ? value.toString() : "", VALUE_FONT));
                valueCell.setPadding(6);
                table.addCell(valueCell);
            }

            // System fields
            addSystemField(table, "Created At", record.get("createdAt"));
            addSystemField(table, "Updated At", record.get("updatedAt"));
            addSystemField(table, "Created By", record.get("createdBy"));

            document.add(table);
            document.close();

            return baos.toByteArray();
        } catch (Exception e) {
            throw new PlatformException("Failed to generate PDF: " + e.getMessage());
        }
    }

    /**
     * Generate a tabular PDF for multiple records.
     */
    @Transactional(readOnly = true)
    public byte[] generateTablePdf(Long entityId) {
        List<MetaFieldDefinition> fieldDefs = fieldDefService.getCachedFieldDefinitions(entityId);
        List<MetaFieldDefinition> visibleFields = fieldDefs.stream()
                .filter(f -> !COMPUTED_TYPES.contains(f.getFieldType()))
                .toList();

        Page<Map<String, Object>> page = recordService.findAll(entityId, 0, 500, "id", "asc", null);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate(), 20, 20, 30, 30);
            PdfWriter.getInstance(document, baos);
            document.open();

            // Title
            Paragraph title = new Paragraph("Records Export", TITLE_FONT);
            title.setSpacingAfter(15);
            document.add(title);

            // Summary
            document.add(new Paragraph(
                    String.format("Total: %d records", page.getTotalElements()), VALUE_FONT));
            document.add(Chunk.NEWLINE);

            int colCount = Math.min(visibleFields.size(), 10); // Limit columns for readability
            PdfPTable table = new PdfPTable(colCount);
            table.setWidthPercentage(100);

            // Headers
            for (int i = 0; i < colCount; i++) {
                PdfPCell cell = new PdfPCell(new Phrase(
                        visibleFields.get(i).getLabel() != null
                                ? visibleFields.get(i).getLabel()
                                : visibleFields.get(i).getName(),
                        HEADER_FONT));
                cell.setBackgroundColor(HEADER_BG);
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }

            // Data rows
            for (Map<String, Object> record : page.getContent()) {
                for (int i = 0; i < colCount; i++) {
                    Object val = record.get(visibleFields.get(i).getName());
                    PdfPCell cell = new PdfPCell(new Phrase(
                            val != null ? val.toString() : "", VALUE_FONT));
                    cell.setPadding(4);
                    table.addCell(cell);
                }
            }

            document.add(table);
            document.close();

            return baos.toByteArray();
        } catch (Exception e) {
            throw new PlatformException("Failed to generate table PDF: " + e.getMessage());
        }
    }

    private void addSystemField(PdfPTable table, String label, Object value) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, LABEL_FONT));
        labelCell.setPadding(6);
        labelCell.setBackgroundColor(new Color(245, 245, 245));
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(
                value != null ? value.toString() : "", VALUE_FONT));
        valueCell.setPadding(6);
        table.addCell(valueCell);
    }
}
