package com.platform.api.controller.document;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.document.DeclineSignatureRequest;
import com.platform.model.dto.document.SignDocumentRequest;
import com.platform.model.dto.document.SignatureRequestCreateRequest;
import com.platform.model.dto.document.SignatureRequestResponse;
import com.platform.service.document.DocumentSignatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/signatures")
@RequiredArgsConstructor
@Tag(name = "E-Signatures", description = "Document signature request and signing workflows")
public class DocumentSignatureController {

    private final DocumentSignatureService signatureService;

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a signature request")
    public ApiResponse<SignatureRequestResponse> createRequest(
            @Valid @RequestBody SignatureRequestCreateRequest request) {
        return ApiResponse.success(signatureService.createRequest(request));
    }

    @GetMapping("/requests")
    @Operation(summary = "List my signature requests (sent)")
    public ApiResponse<List<SignatureRequestResponse>> listMyRequests() {
        return ApiResponse.success(signatureService.listMyRequests());
    }

    @GetMapping("/requests/{id}")
    @Operation(summary = "Get signature request detail")
    public ApiResponse<SignatureRequestResponse> getRequest(@PathVariable Long id) {
        return ApiResponse.success(signatureService.getRequest(id));
    }

    @GetMapping("/pending")
    @Operation(summary = "List my pending signatures")
    public ApiResponse<List<SignatureRequestResponse>> listPendingForMe() {
        return ApiResponse.success(signatureService.listPendingForMe());
    }

    @PostMapping("/requests/{id}/sign")
    @Operation(summary = "Sign a document")
    public ApiResponse<SignatureRequestResponse> sign(
            @PathVariable Long id,
            @Valid @RequestBody SignDocumentRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.success(signatureService.sign(id, request,
                httpRequest.getRemoteAddr(), httpRequest.getHeader("User-Agent")));
    }

    @PostMapping("/requests/{id}/decline")
    @Operation(summary = "Decline to sign a document")
    public ApiResponse<SignatureRequestResponse> decline(
            @PathVariable Long id,
            @RequestBody(required = false) DeclineSignatureRequest request,
            HttpServletRequest httpRequest) {
        return ApiResponse.success(signatureService.decline(id, request,
                httpRequest.getRemoteAddr(), httpRequest.getHeader("User-Agent")));
    }

    @PostMapping("/requests/{id}/cancel")
    @Operation(summary = "Cancel a signature request (requester only)")
    public ApiResponse<Void> cancel(@PathVariable Long id) {
        signatureService.cancelRequest(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/requests/{requestId}/signatures/{signatureId}/remind")
    @Operation(summary = "Send a reminder to a signer")
    public ApiResponse<Void> sendReminder(
            @PathVariable Long requestId,
            @PathVariable Long signatureId) {
        signatureService.sendReminder(requestId, signatureId);
        return ApiResponse.success(null);
    }
}
