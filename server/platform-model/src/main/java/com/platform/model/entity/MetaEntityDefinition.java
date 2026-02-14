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
@Table(name = "meta_entity_definition")
@Getter
@Setter
@NoArgsConstructor
public class MetaEntityDefinition extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = label
    public String getLabel() { return getText02(); }
    public void setLabel(String v) { setText02(v); }

    // text_03 = pluralLabel
    public String getPluralLabel() { return getText03(); }
    public void setPluralLabel(String v) { setText03(v); }

    // text_04 = description
    public String getDescription() { return getText04(); }
    public void setDescription(String v) { setText04(v); }

    // text_05 = icon
    public String getIcon() { return getText05(); }
    public void setIcon(String v) { setText05(v); }

    // text_06 = module
    public String getModule() { return getText06(); }
    public void setModule(String v) { setText06(v); }

    // text_07 = tableName
    public String getTableName() { return getText07(); }
    public void setTableName(String v) { setText07(v); }

    // text_08 = apiPath
    public String getApiPath() { return getText08(); }
    public void setApiPath(String v) { setText08(v); }

    // text_09 = color
    public String getColor() { return getText09(); }
    public void setColor(String v) { setText09(v); }

    // text_10 = nameFieldId
    public String getNameFieldId() { return getText10(); }
    public void setNameFieldId(String v) { setText10(v); }

    // bigint_01 = sortOrder
    public Long getSortOrder() { return getBigint01(); }
    public void setSortOrder(Long v) { setBigint01(v); }

    // bigint_02 = isSystem (0/1)
    public Boolean getIsSystem() { return getBigint02() != null && getBigint02() == 1L; }
    public void setIsSystem(Boolean v) { setBigint02(v != null && v ? 1L : 0L); }

    // bigint_03 = isAuditable (0/1)
    public Boolean getIsAuditable() { return getBigint03() != null && getBigint03() == 1L; }
    public void setIsAuditable(Boolean v) { setBigint03(v != null && v ? 1L : 0L); }

    // bigint_04 = isSearchable (0/1)
    public Boolean getIsSearchable() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsSearchable(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }

    // bigint_05 = maxRecords
    public Long getMaxRecords() { return getBigint05(); }
    public void setMaxRecords(Long v) { setBigint05(v); }
}
