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
@Table(name = "meta_dashboard")
@Getter
@Setter
@NoArgsConstructor
public class MetaDashboard extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = description
    public String getDescription() { return getText02(); }
    public void setDescription(String v) { setText02(v); }

    // text_03 = widgetsJson (JSON array of widget configs)
    public String getWidgetsJson() { return getText03(); }
    public void setWidgetsJson(String v) { setText03(v); }

    // text_04 = layoutJson (grid layout metadata)
    public String getLayoutJson() { return getText04(); }
    public void setLayoutJson(String v) { setText04(v); }

    // text_05 = color (theme color)
    public String getColor() { return getText05(); }
    public void setColor(String v) { setText05(v); }

    // bigint_01 = ownerUserId
    public Long getOwnerUserId() { return getBigint01(); }
    public void setOwnerUserId(Long v) { setBigint01(v); }

    // bigint_02 = isPublic (0/1)
    public Boolean getIsPublic() { return getBigint02() != null && getBigint02() == 1L; }
    public void setIsPublic(Boolean v) { setBigint02(v != null && v ? 1L : 0L); }

    // bigint_03 = isDefault (0/1)
    public Boolean getIsDefault() { return getBigint03() != null && getBigint03() == 1L; }
    public void setIsDefault(Boolean v) { setBigint03(v != null && v ? 1L : 0L); }
}
