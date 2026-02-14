package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "ldap_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LdapConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private Long tenantId;

    @Builder.Default
    @Column(nullable = false)
    private Boolean enabled = false;

    @Column(name = "server_url", nullable = false, length = 1000)
    private String serverUrl;

    @Column(name = "base_dn", nullable = false, length = 500)
    private String baseDn;

    @Column(name = "bind_dn", length = 500)
    private String bindDn;

    @Column(name = "bind_password", length = 500)
    private String bindPassword;

    @Builder.Default
    @Column(name = "user_search_base", length = 500)
    private String userSearchBase = "ou=users";

    @Builder.Default
    @Column(name = "user_search_filter", length = 500)
    private String userSearchFilter = "(uid={0})";

    @Builder.Default
    @Column(name = "email_attribute", length = 100)
    private String emailAttribute = "mail";

    @Builder.Default
    @Column(name = "first_name_attr", length = 100)
    private String firstNameAttr = "givenName";

    @Builder.Default
    @Column(name = "last_name_attr", length = 100)
    private String lastNameAttr = "sn";

    @Column(name = "group_search_base", length = 500)
    private String groupSearchBase;

    @Column(name = "group_search_filter", length = 500)
    private String groupSearchFilter;

    @Builder.Default
    @Column(name = "auto_provision", nullable = false)
    private Boolean autoProvision = true;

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
