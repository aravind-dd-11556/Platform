package com.platform.service.document;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.document.*;
import com.platform.model.entity.AuxFile;
import com.platform.model.entity.DocumentActivityLog;
import com.platform.model.entity.DocumentSignature;
import com.platform.model.entity.DocumentSignatureRequest;
import com.platform.repository.document.AuxFileRepository;
import com.platform.repository.document.DocumentActivityLogRepository;
import com.platform.repository.document.DocumentSignatureRepository;
import com.platform.repository.document.DocumentSignatureRequestRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class DocumentSignatureService {

    private final DocumentSignatureRequestRepository requestRepository;
    private final DocumentSignatureRepository signatureRepository;
    private final AuxFileRepository fileRepository;
    private final DocumentActivityLogRepository activityLogRepository;

    public SignatureRequestResponse createRequest(SignatureRequestCreateRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        // Verify document exists
        AuxFile document = fileRepository.findByIdAndTenantIdAndStatusNot(
                        request.getDocumentId(), tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Document", request.getDocumentId()));

        // Create signature request envelope
        DocumentSignatureRequest sigReq = DocumentSignatureRequest.builder()
                .tenantId(tenantId)
                .documentId(request.getDocumentId())
                .requesterId(userId)
                .title(request.getTitle() != null ? request.getTitle() : "Signature request for " + document.getFileName())
                .message(request.getMessage())
                .signingType(request.getSigningType() != null ? request.getSigningType() : "PARALLEL")
                .requestStatus("PENDING")
                .status(StatusConstants.ACTIVE)
                .build();

        if (request.getExpiresInDays() != null && request.getExpiresInDays() > 0) {
            sigReq.setExpiresAt(Instant.now().plus(request.getExpiresInDays(), ChronoUnit.DAYS));
        }

        DocumentSignatureRequest savedReq = requestRepository.save(sigReq);

        // Create individual signer entries
        int orderCounter = 1;
        for (SignerInfo signer : request.getSigners()) {
            DocumentSignature sig = DocumentSignature.builder()
                    .tenantId(tenantId)
                    .signatureRequestId(savedReq.getId())
                    .signerUserId(signer.getUserId())
                    .signerEmail(signer.getEmail())
                    .signOrder(signer.getOrder() != null ? signer.getOrder() : orderCounter)
                    .signerStatus("PENDING")
                    .status(StatusConstants.ACTIVE)
                    .build();
            signatureRepository.save(sig);
            orderCounter++;
        }

        logActivity(document.getId(), tenantId, userId, savedReq.getId(), "SIGNATURE_REQUESTED",
                "Signature request created with " + request.getSigners().size() + " signer(s)");

        log.info("Created signature request: id={}, document={}", savedReq.getId(), document.getFileName());
        return toRequestResponse(savedReq, document.getFileName());
    }

    @Transactional(readOnly = true)
    public List<SignatureRequestResponse> listMyRequests() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        return requestRepository.findAllByTenantIdAndRequesterIdAndStatusNotOrderByCreatedAtDesc(
                        tenantId, userId, StatusConstants.DELETED)
                .stream().map(req -> toRequestResponse(req, getDocumentName(req.getDocumentId(), tenantId)))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<SignatureRequestResponse> listPendingForMe() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        // Find all pending signatures for this user
        List<DocumentSignature> pendingSigs = signatureRepository
                .findAllByTenantIdAndSignerUserIdAndSignerStatusAndStatusNot(
                        tenantId, userId, "PENDING", StatusConstants.DELETED);

        // Load the requests for those signatures
        return pendingSigs.stream()
                .map(sig -> {
                    DocumentSignatureRequest req = requestRepository
                            .findByIdAndTenantIdAndStatusNot(sig.getSignatureRequestId(), tenantId, StatusConstants.DELETED)
                            .orElse(null);
                    if (req == null) return null;
                    return toRequestResponse(req, getDocumentName(req.getDocumentId(), tenantId));
                })
                .filter(r -> r != null)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SignatureRequestResponse getRequest(Long requestId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        DocumentSignatureRequest req = findRequest(requestId, tenantId);
        return toRequestResponse(req, getDocumentName(req.getDocumentId(), tenantId));
    }

    public SignatureRequestResponse sign(Long requestId, SignDocumentRequest signReq, String ipAddress, String userAgent) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DocumentSignatureRequest req = findRequest(requestId, tenantId);

        if (!"PENDING".equals(req.getRequestStatus())) {
            throw new ValidationException("This signature request is no longer pending");
        }

        // Check expiry
        if (req.getExpiresAt() != null && Instant.now().isAfter(req.getExpiresAt())) {
            req.setRequestStatus("EXPIRED");
            requestRepository.save(req);
            throw new ValidationException("This signature request has expired");
        }

        // Find this user's signature entry
        List<DocumentSignature> signers = signatureRepository
                .findAllBySignatureRequestIdAndStatusNotOrderBySignOrderAsc(requestId, StatusConstants.DELETED);

        DocumentSignature mySig = signers.stream()
                .filter(s -> s.getSignerUserId().equals(userId) && "PENDING".equals(s.getSignerStatus()))
                .findFirst()
                .orElseThrow(() -> new ValidationException("You are not a pending signer for this request"));

        // For SEQUENTIAL signing, validate it's this signer's turn
        if ("SEQUENTIAL".equals(req.getSigningType())) {
            long signedCount = signers.stream()
                    .filter(s -> "SIGNED".equals(s.getSignerStatus()))
                    .count();
            if (mySig.getSignOrder() != signedCount + 1) {
                throw new ValidationException("It is not your turn to sign yet");
            }
        }

        // Record signature
        mySig.setSignerStatus("SIGNED");
        mySig.setSignedAt(Instant.now());
        mySig.setSignatureData(signReq.getSignatureData());
        mySig.setSignatureType(signReq.getSignatureType());
        mySig.setIpAddress(ipAddress);
        mySig.setUserAgent(userAgent);
        signatureRepository.save(mySig);

        // Check if all signers are done
        long totalSigners = signatureRepository.countBySignatureRequestIdAndStatusNot(requestId, StatusConstants.DELETED);
        long signedCount = signatureRepository.countBySignatureRequestIdAndSignerStatusAndStatusNot(
                requestId, "SIGNED", StatusConstants.DELETED);

        if (signedCount >= totalSigners) {
            req.setRequestStatus("COMPLETED");
            req.setCompletedAt(Instant.now());
            requestRepository.save(req);
            logActivity(req.getDocumentId(), tenantId, userId, requestId, "SIGNATURE_COMPLETED",
                    "All signers have signed");
        } else {
            logActivity(req.getDocumentId(), tenantId, userId, requestId, "SIGNED",
                    "Signed by user " + userId);
        }

        log.info("Signature recorded: requestId={}, userId={}", requestId, userId);
        return toRequestResponse(req, getDocumentName(req.getDocumentId(), tenantId));
    }

    public SignatureRequestResponse decline(Long requestId, DeclineSignatureRequest declineReq,
                                             String ipAddress, String userAgent) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DocumentSignatureRequest req = findRequest(requestId, tenantId);

        List<DocumentSignature> signers = signatureRepository
                .findAllBySignatureRequestIdAndStatusNotOrderBySignOrderAsc(requestId, StatusConstants.DELETED);

        DocumentSignature mySig = signers.stream()
                .filter(s -> s.getSignerUserId().equals(userId) && "PENDING".equals(s.getSignerStatus()))
                .findFirst()
                .orElseThrow(() -> new ValidationException("You are not a pending signer for this request"));

        mySig.setSignerStatus("DECLINED");
        mySig.setDeclinedAt(Instant.now());
        mySig.setDeclineReason(declineReq != null ? declineReq.getReason() : null);
        mySig.setIpAddress(ipAddress);
        mySig.setUserAgent(userAgent);
        signatureRepository.save(mySig);

        req.setRequestStatus("DECLINED");
        requestRepository.save(req);

        logActivity(req.getDocumentId(), tenantId, userId, requestId, "SIGNATURE_DECLINED",
                declineReq != null ? declineReq.getReason() : null);

        log.info("Signature declined: requestId={}, userId={}", requestId, userId);
        return toRequestResponse(req, getDocumentName(req.getDocumentId(), tenantId));
    }

    public void cancelRequest(Long requestId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DocumentSignatureRequest req = findRequest(requestId, tenantId);

        if (!req.getRequesterId().equals(userId)) {
            throw new ValidationException("Only the requester can cancel a signature request");
        }

        req.setRequestStatus("CANCELLED");
        requestRepository.save(req);

        logActivity(req.getDocumentId(), tenantId, userId, requestId, "SIGNATURE_CANCELLED", null);
        log.info("Cancelled signature request: id={}", requestId);
    }

    public void sendReminder(Long requestId, Long signatureId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();
        DocumentSignatureRequest req = findRequest(requestId, tenantId);

        if (!req.getRequesterId().equals(userId)) {
            throw new ValidationException("Only the requester can send reminders");
        }

        List<DocumentSignature> signers = signatureRepository
                .findAllBySignatureRequestIdAndStatusNotOrderBySignOrderAsc(requestId, StatusConstants.DELETED);

        DocumentSignature sig = signers.stream()
                .filter(s -> s.getId().equals(signatureId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Signature", signatureId));

        sig.setReminderCount(sig.getReminderCount() + 1);
        sig.setReminderSentAt(Instant.now());
        signatureRepository.save(sig);

        logActivity(req.getDocumentId(), tenantId, userId, requestId, "REMINDER_SENT",
                "Reminder sent to signer " + sig.getSignerUserId());
        log.info("Reminder sent: requestId={}, signatureId={}", requestId, signatureId);
    }

    // --- Private helpers ---

    private DocumentSignatureRequest findRequest(Long requestId, Long tenantId) {
        return requestRepository.findByIdAndTenantIdAndStatusNot(requestId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("SignatureRequest", requestId));
    }

    private String getDocumentName(Long documentId, Long tenantId) {
        return fileRepository.findByIdAndTenantIdAndStatusNot(documentId, tenantId, StatusConstants.DELETED)
                .map(AuxFile::getFileName)
                .orElse("Unknown");
    }

    private void logActivity(Long documentId, Long tenantId, Long userId, Long sigReqId,
                              String activityType, String details) {
        DocumentActivityLog logEntry = DocumentActivityLog.builder()
                .tenantId(tenantId)
                .documentId(documentId)
                .signatureRequestId(sigReqId)
                .userId(userId)
                .activityType(activityType)
                .details(details)
                .build();
        activityLogRepository.save(logEntry);
    }

    private SignatureRequestResponse toRequestResponse(DocumentSignatureRequest req, String documentName) {
        List<DocumentSignature> signers = signatureRepository
                .findAllBySignatureRequestIdAndStatusNotOrderBySignOrderAsc(req.getId(), StatusConstants.DELETED);

        List<SignatureResponse> sigResponses = signers.stream().map(sig ->
                SignatureResponse.builder()
                        .id(sig.getId())
                        .signerUserId(sig.getSignerUserId())
                        .signerEmail(sig.getSignerEmail())
                        .signOrder(sig.getSignOrder())
                        .signerStatus(sig.getSignerStatus())
                        .signedAt(sig.getSignedAt() != null ? sig.getSignedAt().toString() : null)
                        .declinedAt(sig.getDeclinedAt() != null ? sig.getDeclinedAt().toString() : null)
                        .declineReason(sig.getDeclineReason())
                        .signatureType(sig.getSignatureType())
                        .reminderCount(sig.getReminderCount())
                        .build()
        ).collect(Collectors.toList());

        return SignatureRequestResponse.builder()
                .id(req.getId())
                .documentId(req.getDocumentId())
                .documentName(documentName)
                .requesterId(req.getRequesterId())
                .title(req.getTitle())
                .message(req.getMessage())
                .signingType(req.getSigningType())
                .requestStatus(req.getRequestStatus())
                .expiresAt(req.getExpiresAt() != null ? req.getExpiresAt().toString() : null)
                .completedAt(req.getCompletedAt() != null ? req.getCompletedAt().toString() : null)
                .signatures(sigResponses)
                .createdAt(req.getCreatedAt() != null ? req.getCreatedAt().toString() : null)
                .updatedAt(req.getUpdatedAt() != null ? req.getUpdatedAt().toString() : null)
                .build();
    }
}
