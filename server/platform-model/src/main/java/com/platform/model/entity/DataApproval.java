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
@Table(name = "data_approval")
@Getter
@Setter
@NoArgsConstructor
public class DataApproval {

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
    @Column(name = "text_06", columnDefinition = "TEXT") private String text06;
    @Column(name = "text_07", columnDefinition = "TEXT") private String text07;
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

    // text_01 = approvalStatus (PENDING, APPROVED, REJECTED, CANCELLED)
    public String getApprovalStatus() { return text01; }
    public void setApprovalStatus(String v) { this.text01 = v; }

    // text_02 = comments
    public String getComments() { return text02; }
    public void setComments(String v) { this.text02 = v; }

    // text_03 = requestReason
    public String getRequestReason() { return text03; }
    public void setRequestReason(String v) { this.text03 = v; }

    // bigint_01 = ruleId (FK to meta_workflow_rule)
    public Long getRuleId() { return bigint01; }
    public void setRuleId(Long v) { this.bigint01 = v; }

    // bigint_02 = recordId
    public Long getRecordId() { return bigint02; }
    public void setRecordId(Long v) { this.bigint02 = v; }

    // bigint_03 = approverUserId
    public Long getApproverUserId() { return bigint03; }
    public void setApproverUserId(Long v) { this.bigint03 = v; }

    // bigint_04 = requestedByUserId
    public Long getRequestedByUserId() { return bigint04; }
    public void setRequestedByUserId(Long v) { this.bigint04 = v; }

    // bigint_05 = respondedAtEpoch (millis)
    public Long getRespondedAtEpoch() { return bigint05; }
    public void setRespondedAtEpoch(Long v) { this.bigint05 = v; }

    // text_04 = chainJson (JSON array of approval steps)
    public String getChainJson() { return text04; }
    public void setChainJson(String v) { this.text04 = v; }

    // text_05 = currentStep (step number as string)
    public String getCurrentStep() { return text05; }
    public void setCurrentStep(String v) { this.text05 = v; }

    // text_06 = escalationConfigJson
    public String getEscalationConfigJson() { return text06; }
    public void setEscalationConfigJson(String v) { this.text06 = v; }

    // text_07 = chainStatus (PENDING, IN_PROGRESS, APPROVED, REJECTED, ESCALATED)
    public String getChainStatus() { return text07; }
    public void setChainStatus(String v) { this.text07 = v; }
}
