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
@Table(name = "meta_validation_rule")
@Getter
@Setter
@NoArgsConstructor
public class MetaValidationRule extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = label
    public String getLabel() { return getText02(); }
    public void setLabel(String v) { setText02(v); }

    // text_03 = ruleType
    public String getRuleType() { return getText03(); }
    public void setRuleType(String v) { setText03(v); }

    // text_04 = expression
    public String getExpression() { return getText04(); }
    public void setExpression(String v) { setText04(v); }

    // text_05 = errorMessage
    public String getErrorMessage() { return getText05(); }
    public void setErrorMessage(String v) { setText05(v); }

    // text_06 = fieldName
    public String getFieldName() { return getText06(); }
    public void setFieldName(String v) { setText06(v); }

    // text_07 = condition
    public String getCondition() { return getText07(); }
    public void setCondition(String v) { setText07(v); }

    // text_08 = description
    public String getDescription() { return getText08(); }
    public void setDescription(String v) { setText08(v); }

    // text_09 = severity
    public String getSeverity() { return getText09(); }
    public void setSeverity(String v) { setText09(v); }

    // bigint_01 = entityDefinitionId
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = fieldDefinitionId
    public Long getFieldDefinitionId() { return getBigint02(); }
    public void setFieldDefinitionId(Long v) { setBigint02(v); }

    // bigint_03 = sortOrder
    public Long getSortOrder() { return getBigint03(); }
    public void setSortOrder(Long v) { setBigint03(v); }

    // bigint_04 = isActive (0/1)
    public Boolean getIsActive() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsActive(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }
}
