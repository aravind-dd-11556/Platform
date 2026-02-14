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
@Table(name = "meta_workflow")
@Getter
@Setter
@NoArgsConstructor
public class MetaWorkflow extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = description
    public String getDescription() { return getText02(); }
    public void setDescription(String v) { setText02(v); }

    // text_03 = triggerType
    public String getTriggerType() { return getText03(); }
    public void setTriggerType(String v) { setText03(v); }

    // text_04 = conditionsJson — widened to TEXT via V15
    public String getConditionsJson() { return getText04(); }
    public void setConditionsJson(String v) { setText04(v); }

    // text_05 = stepsJson (ordered list of step definitions) — widened to TEXT via V15
    public String getStepsJson() { return getText05(); }
    public void setStepsJson(String v) { setText05(v); }

    // text_06 = cronExpression (for SCHEDULED triggers)
    public String getCronExpression() { return getText06(); }
    public void setCronExpression(String v) { setText06(v); }

    // text_07 = fieldChangedName (for FIELD_CHANGED triggers)
    public String getFieldChangedName() { return getText07(); }
    public void setFieldChangedName(String v) { setText07(v); }

    // text_08 = conditionLogic (AND / OR)
    public String getConditionLogic() { return getText08(); }
    public void setConditionLogic(String v) { setText08(v); }

    // bigint_01 = entityDefinitionId
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = isActive (0 or 1)
    public Boolean getIsActive() { return getBigint02() != null && getBigint02() == 1L; }
    public void setIsActive(Boolean v) { setBigint02(v != null && v ? 1L : 0L); }

    // bigint_03 = executionCount
    public Long getExecutionCount() { return getBigint03(); }
    public void setExecutionCount(Long v) { setBigint03(v); }

    // bigint_04 = timeoutMinutes
    public Long getTimeoutMinutes() { return getBigint04(); }
    public void setTimeoutMinutes(Long v) { setBigint04(v); }
}
