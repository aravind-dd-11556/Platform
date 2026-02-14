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
@Table(name = "data_workflow_instance")
@Getter
@Setter
@NoArgsConstructor
public class DataWorkflowInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_id", nullable = false)
    private Long entityId;

    @Column(name = "parent_id")
    private Long parentId;

    // 20 text columns (VARCHAR(1000), text_03 widened to TEXT via V15)
    @Column(name = "text_01", length = 1000) private String text01;
    @Column(name = "text_02", length = 1000) private String text02;
    @Column(name = "text_03", columnDefinition = "TEXT") private String text03;
    @Column(name = "text_04", length = 1000) private String text04;
    @Column(name = "text_05", length = 1000) private String text05;
    @Column(name = "text_06", length = 1000) private String text06;
    @Column(name = "text_07", length = 1000) private String text07;
    @Column(name = "text_08", length = 1000) private String text08;
    @Column(name = "text_09", length = 1000) private String text09;
    @Column(name = "text_10", length = 1000) private String text10;
    @Column(name = "text_11", length = 1000) private String text11;
    @Column(name = "text_12", length = 1000) private String text12;
    @Column(name = "text_13", length = 1000) private String text13;
    @Column(name = "text_14", length = 1000) private String text14;
    @Column(name = "text_15", length = 1000) private String text15;
    @Column(name = "text_16", length = 1000) private String text16;
    @Column(name = "text_17", length = 1000) private String text17;
    @Column(name = "text_18", length = 1000) private String text18;
    @Column(name = "text_19", length = 1000) private String text19;
    @Column(name = "text_20", length = 1000) private String text20;

    // 20 bigint columns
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

    // text_01 = instanceStatus (RUNNING, COMPLETED, FAILED, CANCELLED)
    public String getInstanceStatus() { return text01; }
    public void setInstanceStatus(String v) { this.text01 = v; }

    // text_02 = currentStepName
    public String getCurrentStepName() { return text02; }
    public void setCurrentStepName(String v) { this.text02 = v; }

    // text_03 = executionLogJson (JSON array of step results)
    public String getExecutionLogJson() { return text03; }
    public void setExecutionLogJson(String v) { this.text03 = v; }

    // text_04 = errorMessage
    public String getErrorMessage() { return text04; }
    public void setErrorMessage(String v) { this.text04 = v; }

    // text_05 = triggerPayloadJson
    public String getTriggerPayloadJson() { return text05; }
    public void setTriggerPayloadJson(String v) { this.text05 = v; }

    // text_06 = ruleName (denormalized for display)
    public String getRuleName() { return text06; }
    public void setRuleName(String v) { this.text06 = v; }

    // bigint_01 = ruleOrWorkflowId
    public Long getRuleOrWorkflowId() { return bigint01; }
    public void setRuleOrWorkflowId(Long v) { this.bigint01 = v; }

    // bigint_02 = recordId
    public Long getRecordId() { return bigint02; }
    public void setRecordId(Long v) { this.bigint02 = v; }

    // bigint_03 = triggeredByUserId
    public Long getTriggeredByUserId() { return bigint03; }
    public void setTriggeredByUserId(Long v) { this.bigint03 = v; }

    // bigint_04 = currentStepIndex
    public Long getCurrentStepIndex() { return bigint04; }
    public void setCurrentStepIndex(Long v) { this.bigint04 = v; }

    // bigint_05 = startedAtEpoch
    public Long getStartedAtEpoch() { return bigint05; }
    public void setStartedAtEpoch(Long v) { this.bigint05 = v; }

    // bigint_06 = completedAtEpoch
    public Long getCompletedAtEpoch() { return bigint06; }
    public void setCompletedAtEpoch(Long v) { this.bigint06 = v; }
}
