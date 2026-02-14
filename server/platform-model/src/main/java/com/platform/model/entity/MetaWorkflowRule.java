package com.platform.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "meta_workflow_rule")
@Getter
@Setter
@NoArgsConstructor
public class MetaWorkflowRule extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = triggerType (RECORD_CREATED, RECORD_UPDATED, RECORD_DELETED, FIELD_CHANGED, SCHEDULED)
    public String getTriggerType() { return getText02(); }
    public void setTriggerType(String v) { setText02(v); }

    // text_03 = description
    public String getDescription() { return getText03(); }
    public void setDescription(String v) { setText03(v); }

    // text_04 = conditionsJson (JSON array of condition objects) — widened to TEXT via V15
    public String getConditionsJson() { return getText04(); }
    public void setConditionsJson(String v) { setText04(v); }

    // text_05 = actionsJson (JSON array of action objects) — widened to TEXT via V15
    public String getActionsJson() { return getText05(); }
    public void setActionsJson(String v) { setText05(v); }

    // text_06 = cronExpression (for SCHEDULED trigger type)
    public String getCronExpression() { return getText06(); }
    public void setCronExpression(String v) { setText06(v); }

    // text_07 = fieldChangedName (for FIELD_CHANGED trigger type)
    public String getFieldChangedName() { return getText07(); }
    public void setFieldChangedName(String v) { setText07(v); }

    // text_08 = conditionLogic (AND / OR, defaults to AND)
    public String getConditionLogic() { return getText08(); }
    public void setConditionLogic(String v) { setText08(v); }

    // text_09 = executionOrder (SEQUENTIAL / PARALLEL)
    public String getExecutionOrder() { return getText09(); }
    public void setExecutionOrder(String v) { setText09(v); }

    // text_10 = errorHandling (CONTINUE / STOP_ON_ERROR)
    public String getErrorHandling() { return getText10(); }
    public void setErrorHandling(String v) { setText10(v); }

    // bigint_01 = entityDefinitionId (FK to meta_entity_definition.id)
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = workflowId (FK to meta_workflow.id, nullable for standalone rules)
    public Long getWorkflowId() { return getBigint02(); }
    public void setWorkflowId(Long v) { setBigint02(v); }

    // bigint_03 = sortOrder (order within a workflow)
    public Long getSortOrder() { return getBigint03(); }
    public void setSortOrder(Long v) { setBigint03(v); }

    // bigint_04 = isActive (0 or 1)
    public Boolean getIsActive() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsActive(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }

    // bigint_05 = executionCount
    public Long getExecutionCount() { return getBigint05(); }
    public void setExecutionCount(Long v) { setBigint05(v); }

    // bigint_06 = lastExecutionTime (epoch millis)
    public Long getLastExecutionTime() { return getBigint06(); }
    public void setLastExecutionTime(Long v) { setBigint06(v); }

    // bigint_07 = maxExecutionsPerHour (0 = unlimited)
    public Long getMaxExecutionsPerHour() { return getBigint07(); }
    public void setMaxExecutionsPerHour(Long v) { setBigint07(v); }
}
