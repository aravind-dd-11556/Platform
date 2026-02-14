package com.platform.repository.document;

import com.platform.model.entity.DocumentActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentActivityLogRepository extends JpaRepository<DocumentActivityLog, Long> {

    List<DocumentActivityLog> findAllByTenantIdAndDocumentIdOrderByCreatedAtDesc(
            Long tenantId, Long documentId);

    List<DocumentActivityLog> findAllByTenantIdAndSignatureRequestIdOrderByCreatedAtDesc(
            Long tenantId, Long signatureRequestId);
}
