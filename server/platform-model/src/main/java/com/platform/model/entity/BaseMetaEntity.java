package com.platform.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/**
 * Base class for all META tables.
 * Template: 25 TEXT + 25 BIGINT + standard audit columns.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class BaseMetaEntity {

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    // TEXT columns (25)
    @Column(name = "text_01", length = 500) private String text01;
    @Column(name = "text_02", length = 500) private String text02;
    @Column(name = "text_03", length = 500) private String text03;
    @Column(name = "text_04", length = 500) private String text04;
    @Column(name = "text_05", length = 500) private String text05;
    @Column(name = "text_06", length = 500) private String text06;
    @Column(name = "text_07", length = 500) private String text07;
    @Column(name = "text_08", length = 500) private String text08;
    @Column(name = "text_09", length = 500) private String text09;
    @Column(name = "text_10", length = 500) private String text10;
    @Column(name = "text_11", length = 500) private String text11;
    @Column(name = "text_12", length = 500) private String text12;
    @Column(name = "text_13", length = 500) private String text13;
    @Column(name = "text_14", length = 500) private String text14;
    @Column(name = "text_15", length = 500) private String text15;
    @Column(name = "text_16", length = 500) private String text16;
    @Column(name = "text_17", length = 500) private String text17;
    @Column(name = "text_18", length = 500) private String text18;
    @Column(name = "text_19", length = 500) private String text19;
    @Column(name = "text_20", length = 500) private String text20;
    @Column(name = "text_21", length = 500) private String text21;
    @Column(name = "text_22", length = 500) private String text22;
    @Column(name = "text_23", length = 500) private String text23;
    @Column(name = "text_24", length = 500) private String text24;
    @Column(name = "text_25", length = 500) private String text25;

    // BIGINT columns (25)
    @Column(name = "bigint_01") private Long bigint01;
    @Column(name = "bigint_02") private Long bigint02;
    @Column(name = "bigint_03") private Long bigint03;
    @Column(name = "bigint_04") private Long bigint04;
    @Column(name = "bigint_05") private Long bigint05;
    @Column(name = "bigint_06") private Long bigint06;
    @Column(name = "bigint_07") private Long bigint07;
    @Column(name = "bigint_08") private Long bigint08;
    @Column(name = "bigint_09") private Long bigint09;
    @Column(name = "bigint_10") private Long bigint10;
    @Column(name = "bigint_11") private Long bigint11;
    @Column(name = "bigint_12") private Long bigint12;
    @Column(name = "bigint_13") private Long bigint13;
    @Column(name = "bigint_14") private Long bigint14;
    @Column(name = "bigint_15") private Long bigint15;
    @Column(name = "bigint_16") private Long bigint16;
    @Column(name = "bigint_17") private Long bigint17;
    @Column(name = "bigint_18") private Long bigint18;
    @Column(name = "bigint_19") private Long bigint19;
    @Column(name = "bigint_20") private Long bigint20;
    @Column(name = "bigint_21") private Long bigint21;
    @Column(name = "bigint_22") private Long bigint22;
    @Column(name = "bigint_23") private Long bigint23;
    @Column(name = "bigint_24") private Long bigint24;
    @Column(name = "bigint_25") private Long bigint25;

    // Audit columns
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.version == null) {
            this.version = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
