package com.platform.api.controller.pdf;

import com.platform.service.pdf.PdfGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/entities/{entityId}")
@RequiredArgsConstructor
@Tag(name = "PDF Generation", description = "Generate PDF documents from records")
public class PdfController {

    private final PdfGenerationService pdfService;

    @GetMapping("/records/{recordId}/pdf")
    @Operation(summary = "Generate PDF for a single record")
    public ResponseEntity<byte[]> generateRecordPdf(
            @PathVariable Long entityId,
            @PathVariable Long recordId) {
        byte[] pdf = pdfService.generateRecordPdf(entityId, recordId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=record_" + recordId + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/records/pdf")
    @Operation(summary = "Generate tabular PDF for all records")
    public ResponseEntity<byte[]> generateTablePdf(@PathVariable Long entityId) {
        byte[] pdf = pdfService.generateTablePdf(entityId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=entity_" + entityId + "_records.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
