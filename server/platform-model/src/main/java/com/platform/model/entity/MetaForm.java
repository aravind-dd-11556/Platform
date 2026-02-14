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
@Table(name = "meta_form")
@Getter
@Setter
@NoArgsConstructor
public class MetaForm extends BaseMetaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // text_01 = name
    public String getName() { return getText01(); }
    public void setName(String v) { setText01(v); }

    // text_02 = description
    public String getDescription() { return getText02(); }
    public void setDescription(String v) { setText02(v); }

    // text_03 = formType (FORM or SURVEY)
    public String getFormType() { return getText03(); }
    public void setFormType(String v) { setText03(v); }

    // text_04 = fieldsJson (JSON array of FormFieldConfig)
    public String getFieldsJson() { return getText04(); }
    public void setFieldsJson(String v) { setText04(v); }

    // text_05 = pagesJson (JSON array of FormPageConfig)
    public String getPagesJson() { return getText05(); }
    public void setPagesJson(String v) { setText05(v); }

    // text_06 = conditionalLogicJson (JSON array of ConditionalRule)
    public String getConditionalLogicJson() { return getText06(); }
    public void setConditionalLogicJson(String v) { setText06(v); }

    // text_07 = settingsJson (JSON object of FormSettings)
    public String getSettingsJson() { return getText07(); }
    public void setSettingsJson(String v) { setText07(v); }

    // text_08 = slug (unique public URL slug)
    public String getSlug() { return getText08(); }
    public void setSlug(String v) { setText08(v); }

    // text_09 = thankYouMessage
    public String getThankYouMessage() { return getText09(); }
    public void setThankYouMessage(String v) { setText09(v); }

    // text_10 = submitButtonText
    public String getSubmitButtonText() { return getText10(); }
    public void setSubmitButtonText(String v) { setText10(v); }

    // text_11 = headerHtml
    public String getHeaderHtml() { return getText11(); }
    public void setHeaderHtml(String v) { setText11(v); }

    // bigint_01 = entityDefinitionId
    public Long getEntityDefinitionId() { return getBigint01(); }
    public void setEntityDefinitionId(Long v) { setBigint01(v); }

    // bigint_02 = ownerUserId
    public Long getOwnerUserId() { return getBigint02(); }
    public void setOwnerUserId(Long v) { setBigint02(v); }

    // bigint_03 = isPublished (0/1)
    public Boolean getIsPublished() { return getBigint03() != null && getBigint03() == 1L; }
    public void setIsPublished(Boolean v) { setBigint03(v != null && v ? 1L : 0L); }

    // bigint_04 = isPublic (0/1)
    public Boolean getIsPublic() { return getBigint04() != null && getBigint04() == 1L; }
    public void setIsPublic(Boolean v) { setBigint04(v != null && v ? 1L : 0L); }

    // bigint_05 = allowMultipleResponses (0/1)
    public Boolean getAllowMultipleResponses() { return getBigint05() != null && getBigint05() == 1L; }
    public void setAllowMultipleResponses(Boolean v) { setBigint05(v != null && v ? 1L : 0L); }

    // bigint_06 = responseCount
    public Long getResponseCount() { return getBigint06(); }
    public void setResponseCount(Long v) { setBigint06(v); }
}
