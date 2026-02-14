package com.platform.api.controller;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.webhook.WebhookDeliveryResponse;
import com.platform.model.dto.webhook.WebhookEndpointRequest;
import com.platform.model.dto.webhook.WebhookEndpointResponse;
import com.platform.service.webhook.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Webhooks", description = "Webhook endpoint management and delivery tracking")
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
public class WebhookController {

    private final WebhookService webhookService;

    @Operation(
        summary = "Create new webhook endpoint",
        description = "Create a webhook endpoint to receive HTTP callbacks for platform events"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<WebhookEndpointResponse> create(@Valid @RequestBody WebhookEndpointRequest request) {
        WebhookEndpointResponse response = webhookService.create(request);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Get all webhook endpoints",
        description = "List all webhook endpoints for the current tenant"
    )
    @GetMapping
    public ApiResponse<List<WebhookEndpointResponse>> listAll() {
        List<WebhookEndpointResponse> webhooks = webhookService.listAll();
        return ApiResponse.success(webhooks);
    }

    @Operation(
        summary = "Get webhook endpoint by ID",
        description = "Retrieve detailed information about a specific webhook endpoint including delivery statistics"
    )
    @GetMapping("/{id}")
    public ApiResponse<WebhookEndpointResponse> getById(
        @Parameter(description = "Webhook ID") @PathVariable Long id
    ) {
        WebhookEndpointResponse response = webhookService.getById(id);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Update webhook endpoint",
        description = "Update webhook endpoint configuration (URL, events, headers, etc.)"
    )
    @PutMapping("/{id}")
    public ApiResponse<WebhookEndpointResponse> update(
        @Parameter(description = "Webhook ID") @PathVariable Long id,
        @Valid @RequestBody WebhookEndpointRequest request
    ) {
        WebhookEndpointResponse response = webhookService.update(id, request);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Delete webhook endpoint",
        description = "Soft delete a webhook endpoint (deliveries are preserved for audit)"
    )
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ApiResponse<Void> delete(
        @Parameter(description = "Webhook ID") @PathVariable Long id
    ) {
        webhookService.delete(id);
        return ApiResponse.success(null);
    }

    @Operation(
        summary = "Test webhook endpoint",
        description = "Send a test payload to the webhook endpoint to verify configuration"
    )
    @PostMapping("/{id}/test")
    public ApiResponse<WebhookDeliveryResponse> test(
        @Parameter(description = "Webhook ID") @PathVariable Long id
    ) {
        WebhookDeliveryResponse response = webhookService.testWebhook(id);
        return ApiResponse.success(response);
    }

    @Operation(
        summary = "Get webhook delivery history",
        description = "Retrieve paginated list of all delivery attempts for a webhook"
    )
    @GetMapping("/{id}/deliveries")
    public ApiResponse<Page<WebhookDeliveryResponse>> getDeliveries(
        @Parameter(description = "Webhook ID") @PathVariable Long id,
        @Parameter(description = "Page number (0-indexed)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size
    ) {
        Page<WebhookDeliveryResponse> deliveries = webhookService.getDeliveries(id, page, size);
        return ApiResponse.success(deliveries);
    }
}
