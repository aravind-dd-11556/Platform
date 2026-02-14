package com.platform.api.controller.pub;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.form.FormResponse;
import com.platform.model.dto.form.FormSubmitRequest;
import com.platform.service.form.FormSubmissionService;
import com.platform.service.meta.MetaFormService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/public/forms")
@RequiredArgsConstructor
@Tag(name = "Public Forms", description = "Public form access and submission (no authentication required)")
public class PublicFormController {

    private final MetaFormService formService;
    private final FormSubmissionService submissionService;

    @GetMapping("/{slug}")
    @Operation(summary = "Get a public form by slug (no auth)")
    public ApiResponse<FormResponse> getPublicForm(@PathVariable String slug) {
        return ApiResponse.success(formService.findBySlug(slug));
    }

    @PostMapping("/{slug}/submit")
    @Operation(summary = "Submit a public form (no auth)")
    public ApiResponse<Map<String, Object>> submitPublicForm(
            @PathVariable String slug,
            @Valid @RequestBody FormSubmitRequest request) {
        return ApiResponse.success(submissionService.submitPublic(slug, request.getData()));
    }
}
