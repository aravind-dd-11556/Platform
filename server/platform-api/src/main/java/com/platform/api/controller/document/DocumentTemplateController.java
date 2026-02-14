package com.platform.api.controller.document;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.document.DocumentTemplateRequest;
import com.platform.model.dto.document.DocumentTemplateResponse;
import com.platform.model.dto.document.TemplateFillRequest;
import com.platform.model.dto.document.TemplateFillResponse;
import com.platform.service.document.DocumentTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/document-templates")
@RequiredArgsConstructor
@Tag(name = "Document Templates", description = "Document template CRUD and placeholder filling")
public class DocumentTemplateController {

    private final DocumentTemplateService templateService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a document template")
    public ApiResponse<DocumentTemplateResponse> create(@Valid @RequestBody DocumentTemplateRequest request) {
        return ApiResponse.success(templateService.create(request));
    }

    @GetMapping
    @Operation(summary = "List all document templates")
    public ApiResponse<List<DocumentTemplateResponse>> findAll() {
        return ApiResponse.success(templateService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a document template by ID")
    public ApiResponse<DocumentTemplateResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(templateService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a document template")
    public ApiResponse<DocumentTemplateResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody DocumentTemplateRequest request) {
        return ApiResponse.success(templateService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a document template (soft delete)")
    public void delete(@PathVariable Long id) {
        templateService.delete(id);
    }

    @PostMapping("/{id}/fill")
    @Operation(summary = "Fill template with record data and/or additional values")
    public ApiResponse<TemplateFillResponse> fill(
            @PathVariable Long id,
            @RequestBody TemplateFillRequest request) {
        return ApiResponse.success(templateService.fillTemplate(id, request));
    }

    @PostMapping("/extract-placeholders")
    @Operation(summary = "Extract placeholders from content string")
    public ApiResponse<List<String>> extractPlaceholders(@RequestBody String content) {
        return ApiResponse.success(templateService.extractPlaceholders(content));
    }
}
