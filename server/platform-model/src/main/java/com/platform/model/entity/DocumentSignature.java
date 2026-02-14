package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "document_signature")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentSignature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "signature_request_id", nullable = false)
    private Long signatureRequestId;

    @Column(name = "signer_user_id", nullable = false)
    private Long signerUserId;

    @Column(name = "signer_email")
    private String signerEmail;

    @Builder.Default
    @Column(name = "sign_order", nullable = false)
    private Integer signOrder = 1;

    @Builder.Default
    @Column(name = "signer_status", length = 20, nullable = false)
    private String signerStatus = "PENDING";

    @Column(name = "signed_at")
    private Instant signedAt;

    @Column(name = "declined_at")
    private Instant declinedAt;

    @Column(name = "decline_reason", columnDefinition = "TEXT")
    private String declineReason;

    @Column(name = "signature_data", columnDefinition = "TEXT")
    private String signatureData;

    @Column(name = "signature_type", length = 20)
    private String signatureType;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "reminder_sent_at")
    private Instant reminderSentAt;

    @Builder.Default
    @Column(name = "reminder_count", nullable = false)
    private Integer reminderCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Integer version;

    @Builder.Default
    @Column(length = 20, nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
