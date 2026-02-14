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
@Table(name = "meta_relationship")
@Getter
@Setter
@NoArgsConstructor
public class MetaRelationship extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = label
    public String getLabel() { return getText02(); }
    public void setLabel(String v) { setText02(v); }

    // text_03 = relationshipType
    public String getRelationshipType() { return getText03(); }
    public void setRelationshipType(String v) { setText03(v); }

    // text_04 = sourceEntityName
    public String getSourceEntityName() { return getText04(); }
    public void setSourceEntityName(String v) { setText04(v); }

    // text_05 = targetEntityName
    public String getTargetEntityName() { return getText05(); }
    public void setTargetEntityName(String v) { setText05(v); }

    // text_06 = foreignKeyField
    public String getForeignKeyField() { return getText06(); }
    public void setForeignKeyField(String v) { setText06(v); }

    // text_07 = junctionTableName
    public String getJunctionTableName() { return getText07(); }
    public void setJunctionTableName(String v) { setText07(v); }

    // text_08 = cascadeType
    public String getCascadeType() { return getText08(); }
    public void setCascadeType(String v) { setText08(v); }

    // text_09 = description
    public String getDescription() { return getText09(); }
    public void setDescription(String v) { setText09(v); }

    // text_10 = inverseRelationName
    public String getInverseRelationName() { return getText10(); }
    public void setInverseRelationName(String v) { setText10(v); }

    // bigint_01 = sourceEntityId
    public Long getSourceEntityId() { return getBigint01(); }
    public void setSourceEntityId(Long v) { setBigint01(v); }

    // bigint_02 = targetEntityId
    public Long getTargetEntityId() { return getBigint02(); }
    public void setTargetEntityId(Long v) { setBigint02(v); }

    // bigint_03 = sortOrder
    public Long getSortOrder() { return getBigint03(); }
    public void setSortOrder(Long v) { setBigint03(v); }

    // bigint_04 = isRequired (0/1)
    public Boolean getIsRequired() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsRequired(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }
}
