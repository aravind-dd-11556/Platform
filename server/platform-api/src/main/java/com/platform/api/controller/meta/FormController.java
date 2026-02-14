package com.platform.api.controller.meta;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.form.*;
import com.platform.service.form.FormSubmissionService;
import com.platform.service.meta.MetaFormService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/meta/forms")
@RequiredArgsConstructor
@Tag(name = "Forms & Surveys", description = "Form CRUD, submission, and analytics")
public class FormController {

    private final MetaFormService formService;
    private final FormSubmissionService submissionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a form")
    public ApiResponse<FormResponse> create(@Valid @RequestBody FormRequest request) {
        return ApiResponse.success(formService.create(request));
    }

    @GetMapping
    @Operation(summary = "List all forms")
    public ApiResponse<List<FormResponse>> findAll() {
        return ApiResponse.success(formService.findAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a form by ID")
    public ApiResponse<FormResponse> findById(@PathVariable Long id) {
        return ApiResponse.success(formService.findById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a form")
    public ApiResponse<FormResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody FormRequest request) {
        return ApiResponse.success(formService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a form (soft delete)")
    public void delete(@PathVariable Long id) {
        formService.delete(id);
    }

    @PutMapping("/{id}/publish")
    @Operation(summary = "Publish a form")
    public ApiResponse<FormResponse> publish(@PathVariable Long id) {
        return ApiResponse.success(formService.publish(id));
    }

    @PutMapping("/{id}/unpublish")
    @Operation(summary = "Unpublish a form")
    public ApiResponse<FormResponse> unpublish(@PathVariable Long id) {
        return ApiResponse.success(formService.unpublish(id));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit form data (authenticated)")
    public ApiResponse<Map<String, Object>> submit(
            @PathVariable Long id,
            @Valid @RequestBody FormSubmitRequest request) {
        return ApiResponse.success(submissionService.submitAuthenticated(id, request.getData()));
    }

    @GetMapping("/{id}/responses")
    @Operation(summary = "List form responses")
    public ApiResponse<Page<Map<String, Object>>> getResponses(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(submissionService.getResponses(id, page, size));
    }

    @GetMapping("/{id}/responses/stats")
    @Operation(summary = "Get form response analytics")
    public ApiResponse<FormStatsResponse> getStats(@PathVariable Long id) {
        return ApiResponse.success(submissionService.getStats(id));
    }

    @PostMapping("/{id}/responses/export")
    @Operation(summary = "Export form responses as CSV")
    public void exportCsv(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Page<Map<String, Object>> responses = submissionService.getResponses(id, 0, 10000);

        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"form_" + id + "_responses.csv\"");

        PrintWriter writer = response.getWriter();

        if (!responses.getContent().isEmpty()) {
            Map<String, Object> firstRow = responses.getContent().get(0);
            List<String> headers = firstRow.keySet().stream().toList();
            writer.println(String.join(",", headers));

            for (Map<String, Object> row : responses.getContent()) {
                List<String> values = headers.stream()
                        .map(h -> escapeCsvValue(row.get(h)))
                        .toList();
                writer.println(String.join(",", values));
            }
        }

        writer.flush();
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
