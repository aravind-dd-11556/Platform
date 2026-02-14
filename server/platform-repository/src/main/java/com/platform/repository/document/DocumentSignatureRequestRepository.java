package com.platform.repository.document;

import com.platform.model.entity.DocumentSignatureRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentSignatureRequestRepository extends JpaRepository<DocumentSignatureRequest, Long> {

    Optional<DocumentSignatureRequest> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    List<DocumentSignatureRequest> findAllByTenantIdAndRequesterIdAndStatusNotOrderByCreatedAtDesc(
            Long tenantId, Long requesterId, String status);

    List<DocumentSignatureRequest> findAllByTenantIdAndStatusNotOrderByCreatedAtDesc(
            Long tenantId, String status);

    List<DocumentSignatureRequest> findAllByTenantIdAndDocumentIdAndStatusNot(
            Long tenantId, Long documentId, String status);
}
