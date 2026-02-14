package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "security_policy")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private Long tenantId;

    @Builder.Default
    @Column(name = "min_password_length", nullable = false)
    private Integer minPasswordLength = 8;

    @Builder.Default
    @Column(name = "require_uppercase", nullable = false)
    private Boolean requireUppercase = true;

    @Builder.Default
    @Column(name = "require_lowercase", nullable = false)
    private Boolean requireLowercase = true;

    @Builder.Default
    @Column(name = "require_digit", nullable = false)
    private Boolean requireDigit = true;

    @Builder.Default
    @Column(name = "require_special_char", nullable = false)
    private Boolean requireSpecialChar = false;

    @Column(name = "password_expiry_days")
    private Integer passwordExpiryDays;

    @Builder.Default
    @Column(name = "password_history_count", nullable = false)
    private Integer passwordHistoryCount = 3;

    @Builder.Default
    @Column(name = "max_login_attempts", nullable = false)
    private Integer maxLoginAttempts = 5;

    @Builder.Default
    @Column(name = "lockout_duration_mins", nullable = false)
    private Integer lockoutDurationMins = 30;

    @Builder.Default
    @Column(name = "session_timeout_mins", nullable = false)
    private Integer sessionTimeoutMins = 1440;

    @Column(name = "ip_whitelist", columnDefinition = "jsonb")
    private String ipWhitelist;

    @Column(name = "ip_blacklist", columnDefinition = "jsonb")
    private String ipBlacklist;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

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
