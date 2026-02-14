package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "saml_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SamlConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private Long tenantId;

    @Builder.Default
    @Column(nullable = false)
    private Boolean enabled = false;

    @Column(name = "entity_id", nullable = false, length = 500)
    private String entityId;

    @Column(name = "idp_entity_id", length = 500)
    private String idpEntityId;

    @Column(name = "idp_sso_url", length = 1000)
    private String idpSsoUrl;

    @Column(name = "idp_certificate", columnDefinition = "TEXT")
    private String idpCertificate;

    @Column(name = "sp_private_key", columnDefinition = "TEXT")
    private String spPrivateKey;

    @Column(name = "sp_certificate", columnDefinition = "TEXT")
    private String spCertificate;

    @Builder.Default
    @Column(name = "name_id_format")
    private String nameIdFormat = "urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attribute_mapping", columnDefinition = "jsonb")
    private Map<String, String> attributeMapping;

    @Builder.Default
    @Column(name = "auto_provision_users", nullable = false)
    private Boolean autoProvisionUsers = true;

    @Column(name = "default_role_id")
    private Long defaultRoleId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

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
