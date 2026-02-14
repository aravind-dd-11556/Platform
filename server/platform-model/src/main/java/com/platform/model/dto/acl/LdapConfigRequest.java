package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LdapConfigRequest {

    private boolean enabled;

    @NotBlank(message = "Server URL is required")
    private String serverUrl;

    @NotBlank(message = "Base DN is required")
    private String baseDn;

    private String bindDn;
    private String bindPassword;
    private String userSearchBase;
    private String userSearchFilter;
    private String emailAttribute;
    private String firstNameAttr;
    private String lastNameAttr;
    private String groupSearchBase;
    private String groupSearchFilter;
    private boolean autoProvision = true;
    private Long defaultRoleId;
}
