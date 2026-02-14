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
@Table(name = "meta_field_definition")
@Getter
@Setter
@NoArgsConstructor
public class MetaFieldDefinition extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = label
    public String getLabel() { return getText02(); }
    public void setLabel(String v) { setText02(v); }

    // text_03 = fieldType
    public String getFieldType() { return getText03(); }
    public void setFieldType(String v) { setText03(v); }

    // text_04 = description
    public String getDescription() { return getText04(); }
    public void setDescription(String v) { setText04(v); }

    // text_05 = defaultValue
    public String getDefaultValue() { return getText05(); }
    public void setDefaultValue(String v) { setText05(v); }

    // text_06 = picklistValues (JSON string)
    public String getPicklistValues() { return getText06(); }
    public void setPicklistValues(String v) { setText06(v); }

    // text_07 = formulaExpression
    public String getFormulaExpression() { return getText07(); }
    public void setFormulaExpression(String v) { setText07(v); }

    // text_08 = lookupEntityName
    public String getLookupEntityName() { return getText08(); }
    public void setLookupEntityName(String v) { setText08(v); }

    // text_09 = lookupFieldName
    public String getLookupFieldName() { return getText09(); }
    public void setLookupFieldName(String v) { setText09(v); }

    // text_10 = validationRegex
    public String getValidationRegex() { return getText10(); }
    public void setValidationRegex(String v) { setText10(v); }

    // text_11 = helpText
    public String getHelpText() { return getText11(); }
    public void setHelpText(String v) { setText11(v); }

    // text_12 = placeholder
    public String getPlaceholder() { return getText12(); }
    public void setPlaceholder(String v) { setText12(v); }

    // text_13 = columnName (physical column assignment, e.g. "text01", "bigint05")
    public String getColumnName() { return getText13(); }
    public void setColumnName(String v) { setText13(v); }

    // bigint_01 = maxLength
    public Long getMaxLength() { return getBigint01(); }
    public void setMaxLength(Long v) { setBigint01(v); }

    // bigint_02 = entityDefinitionId (FK)
    public Long getEntityDefinitionId() { return getBigint02(); }
    public void setEntityDefinitionId(Long v) { setBigint02(v); }

    // bigint_03 = sortOrder
    public Long getSortOrder() { return getBigint03(); }
    public void setSortOrder(Long v) { setBigint03(v); }

    // bigint_04 = required (0/1)
    public Boolean getRequired() { return getBigint04() != null && getBigint04() == 1L; }
    public void setRequired(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }

    // bigint_05 = unique (0/1)
    public Boolean getUnique() { return getBigint05() != null && getBigint05() == 1L; }
    public void setUnique(Boolean v) { setBigint05(v != null && v ? 1L : 0L); }

    // bigint_06 = isSearchable (0/1)
    public Boolean getIsSearchable() { return getBigint06() != null && getBigint06() == 1L; }
    public void setIsSearchable(Boolean v) { setBigint06(v != null && v ? 1L : 0L); }

    // bigint_07 = isSystem (0/1)
    public Boolean getIsSystem() { return getBigint07() != null && getBigint07() == 1L; }
    public void setIsSystem(Boolean v) { setBigint07(v != null && v ? 1L : 0L); }

    // bigint_08 = minValue
    public Long getMinValue() { return getBigint08(); }
    public void setMinValue(Long v) { setBigint08(v); }

    // bigint_09 = maxValue
    public Long getMaxValue() { return getBigint09(); }
    public void setMaxValue(Long v) { setBigint09(v); }

    // bigint_10 = decimalPlaces
    public Long getDecimalPlaces() { return getBigint10(); }
    public void setDecimalPlaces(Long v) { setBigint10(v); }

    // --- Phase 5: Relationship & Advanced Field metadata ---

    // bigint_11 = lookupEntityId (FK to MetaEntityDefinition)
    public Long getLookupEntityId() { return getBigint11(); }
    public void setLookupEntityId(Long v) { setBigint11(v); }

    // bigint_12 = rollupRelationshipId (FK to MetaRelationship)
    public Long getRollupRelationshipId() { return getBigint12(); }
    public void setRollupRelationshipId(Long v) { setBigint12(v); }

    // bigint_13 = mirrorRelationshipId (FK to MetaRelationship)
    public Long getMirrorRelationshipId() { return getBigint13(); }
    public void setMirrorRelationshipId(Long v) { setBigint13(v); }

    // text_14 = rollupFunction (SUM, COUNT, MIN, MAX, AVG)
    public String getRollupFunction() { return getText14(); }
    public void setRollupFunction(String v) { setText14(v); }

    // text_15 = rollupFieldName (field on child entity to aggregate)
    public String getRollupFieldName() { return getText15(); }
    public void setRollupFieldName(String v) { setText15(v); }

    // text_16 = mirrorFieldName (field on related entity to display)
    public String getMirrorFieldName() { return getText16(); }
    public void setMirrorFieldName(String v) { setText16(v); }

    // --- AUTO_NUMBER metadata ---

    // text_17 = autoNumberPrefix (e.g., "REC-", "INV-")
    public String getAutoNumberPrefix() { return getText17(); }
    public void setAutoNumberPrefix(String v) { setText17(v); }

    // text_18 = autoNumberFormat (e.g., "{0000}" for 4-digit padding)
    public String getAutoNumberFormat() { return getText18(); }
    public void setAutoNumberFormat(String v) { setText18(v); }

    // bigint_14 = autoNumberStartValue
    public Long getAutoNumberStartValue() { return getBigint14(); }
    public void setAutoNumberStartValue(Long v) { setBigint14(v); }
}
