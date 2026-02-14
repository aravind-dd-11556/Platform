package com.platform.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "data_notification")
@Getter
@Setter
@NoArgsConstructor
public class DataNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "parent_id")
    private Long parentId;

    // 10 text columns
    @Column(name = "text_01", length = 1000) private String text01;
    @Column(name = "text_02", length = 1000) private String text02;
    @Column(name = "text_03", length = 1000) private String text03;
    @Column(name = "text_04", columnDefinition = "TEXT") private String text04;
    @Column(name = "text_05", columnDefinition = "TEXT") private String text05;
    @Column(name = "text_06", length = 1000) private String text06;
    @Column(name = "text_07", length = 1000) private String text07;
    @Column(name = "text_08", length = 1000) private String text08;
    @Column(name = "text_09", length = 1000) private String text09;
    @Column(name = "text_10", length = 1000) private String text10;

    // 10 bigint columns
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
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
        if (this.version == null) this.version = 1;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Domain aliases

    // text_01 = title
    public String getTitle() { return text01; }
    public void setTitle(String v) { this.text01 = v; }

    // text_02 = message
    public String getMessage() { return text02; }
    public void setMessage(String v) { this.text02 = v; }

    // text_03 = type (INFO, SUCCESS, WARNING, ERROR, APPROVAL, WORKFLOW, SYSTEM)
    public String getType() { return text03; }
    public void setType(String v) { this.text03 = v; }

    // text_04 = actionUrl (link to navigate on click)
    public String getActionUrl() { return text04; }
    public void setActionUrl(String v) { this.text04 = v; }

    // text_05 = metadataJson (extra context as JSON)
    public String getMetadataJson() { return text05; }
    public void setMetadataJson(String v) { this.text05 = v; }

    // text_06 = sourceType (WORKFLOW, APPROVAL, SYSTEM, MANUAL)
    public String getSourceType() { return text06; }
    public void setSourceType(String v) { this.text06 = v; }

    // bigint_01 = recipientUserId
    public Long getRecipientUserId() { return bigint01; }
    public void setRecipientUserId(Long v) { this.bigint01 = v; }

    // bigint_02 = senderUserId (or null for system)
    public Long getSenderUserId() { return bigint02; }
    public void setSenderUserId(Long v) { this.bigint02 = v; }

    // bigint_03 = isRead (0=unread, 1=read)
    public Long getIsRead() { return bigint03; }
    public void setIsRead(Long v) { this.bigint03 = v; }

    // bigint_04 = readAtEpoch (millis)
    public Long getReadAtEpoch() { return bigint04; }
    public void setReadAtEpoch(Long v) { this.bigint04 = v; }

    // bigint_05 = relatedEntityId
    public Long getRelatedEntityId() { return bigint05; }
    public void setRelatedEntityId(Long v) { this.bigint05 = v; }

    // bigint_06 = relatedRecordId
    public Long getRelatedRecordId() { return bigint06; }
    public void setRelatedRecordId(Long v) { this.bigint06 = v; }
}
