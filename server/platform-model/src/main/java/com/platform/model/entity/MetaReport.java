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
@Table(name = "meta_report")
@Getter
@Setter
@NoArgsConstructor
public class MetaReport extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = description
    public String getDescription() { return getText02(); }
    public void setDescription(String v) { setText02(v); }

    // text_03 = reportType (AGGREGATE or TABULAR)
    public String getReportType() { return getText03(); }
    public void setReportType(String v) { setText03(v); }

    // text_04 = columnsJson (JSON array of field names)
    public String getColumnsJson() { return getText04(); }
    public void setColumnsJson(String v) { setText04(v); }

    // text_05 = filterJson (FilterConfig JSON)
    public String getFilterJson() { return getText05(); }
    public void setFilterJson(String v) { setText05(v); }

    // text_06 = groupByJson (JSON array of group-by fields)
    public String getGroupByJson() { return getText06(); }
    public void setGroupByJson(String v) { setText06(v); }

    // text_07 = sortJson (sort config JSON)
    public String getSortJson() { return getText07(); }
    public void setSortJson(String v) { setText07(v); }

    // text_08 = metricFunction (COUNT, SUM, AVG, MAX, MIN)
    public String getMetricFunction() { return getText08(); }
    public void setMetricFunction(String v) { setText08(v); }

    // text_09 = metricField (domain field name for metric)
    public String getMetricField() { return getText09(); }
    public void setMetricField(String v) { setText09(v); }

    // bigint_01 = entityDefinitionId
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = ownerUserId
    public Long getOwnerUserId() { return getBigint02(); }
    public void setOwnerUserId(Long v) { setBigint02(v); }

    // bigint_03 = isPublic (0/1)
    public Boolean getIsPublic() { return getBigint03() != null && getBigint03() == 1L; }
    public void setIsPublic(Boolean v) { setBigint03(v != null && v ? 1L : 0L); }

    // bigint_04 = pageSize
    public Long getPageSize() { return getBigint04(); }
    public void setPageSize(Long v) { setBigint04(v); }

    // text_10 = scheduleEnabled ("true"/"false")
    public String getScheduleEnabled() { return getText10(); }
    public void setScheduleEnabled(String v) { setText10(v); }

    // text_11 = scheduleCron (cron expression or simple: H, D, H:8)
    public String getScheduleCron() { return getText11(); }
    public void setScheduleCron(String v) { setText11(v); }

    // text_12 = scheduleRecipients (comma-separated emails)
    public String getScheduleRecipients() { return getText12(); }
    public void setScheduleRecipients(String v) { setText12(v); }

    // text_13 = scheduleFormat (PDF, EXCEL, CSV)
    public String getScheduleFormat() { return getText13(); }
    public void setScheduleFormat(String v) { setText13(v); }

    // text_14 = lastExecutedAt (ISO timestamp)
    public String getLastExecutedAt() { return getText14(); }
    public void setLastExecutedAt(String v) { setText14(v); }
}
