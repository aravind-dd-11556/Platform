package com.platform.repository.document;

import com.platform.model.entity.DocumentSignature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentSignatureRepository extends JpaRepository<DocumentSignature, Long> {

    List<DocumentSignature> findAllBySignatureRequestIdAndStatusNotOrderBySignOrderAsc(
            Long signatureRequestId, String status);

    // Find pending signatures for a user (across all requests)
    List<DocumentSignature> findAllByTenantIdAndSignerUserIdAndSignerStatusAndStatusNot(
            Long tenantId, Long signerUserId, String signerStatus, String status);

    // Count signers by status for a request
    long countBySignatureRequestIdAndSignerStatusAndStatusNot(
            Long signatureRequestId, String signerStatus, String status);

    // Count total active signers for a request
    long countBySignatureRequestIdAndStatusNot(Long signatureRequestId, String status);
}
