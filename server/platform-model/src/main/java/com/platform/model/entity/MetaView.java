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
@Table(name = "meta_ui_config")
@Getter
@Setter
@NoArgsConstructor
public class MetaView extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = description
    public String getDescription() { return getText02(); }
    public void setDescription(String v) { setText02(v); }

    // text_03 = viewType (SHEET, CUSTOM)
    public String getViewType() { return getText03(); }
    public void setViewType(String v) { setText03(v); }

    // text_04 = columnsJson (JSON array of field names)
    public String getColumnsJson() { return getText04(); }
    public void setColumnsJson(String v) { setText04(v); }

    // text_05 = filterJson (structured filter JSON)
    public String getFilterJson() { return getText05(); }
    public void setFilterJson(String v) { setText05(v); }

    // text_06 = sortJson (sort config JSON)
    public String getSortJson() { return getText06(); }
    public void setSortJson(String v) { setText06(v); }

    // text_07 = color
    public String getColor() { return getText07(); }
    public void setColor(String v) { setText07(v); }

    // text_08 = icon
    public String getIcon() { return getText08(); }
    public void setIcon(String v) { setText08(v); }

    // text_09 = configJson (JSON blob for view-type-specific config)
    public String getConfigJson() { return getText09(); }
    public void setConfigJson(String v) { setText09(v); }

    // bigint_01 = entityDefinitionId
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = ownerUserId
    public Long getOwnerUserId() { return getBigint02(); }
    public void setOwnerUserId(Long v) { setBigint02(v); }

    // bigint_03 = isDefault (0/1)
    public Boolean getIsDefault() { return getBigint03() != null && getBigint03() == 1L; }
    public void setIsDefault(Boolean v) { setBigint03(v != null && v ? 1L : 0L); }

    // bigint_04 = isPublic (0/1)
    public Boolean getIsPublic() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsPublic(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }

    // bigint_05 = sortOrder
    public Long getSortOrder() { return getBigint05(); }
    public void setSortOrder(Long v) { setBigint05(v); }

    // bigint_06 = rowsPerPage
    public Long getRowsPerPage() { return getBigint06(); }
    public void setRowsPerPage(Long v) { setBigint06(v); }
}
