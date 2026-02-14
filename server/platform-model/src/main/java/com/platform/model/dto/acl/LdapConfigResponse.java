package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LdapConfigResponse {

    private Long id;
    private boolean enabled;
    private String serverUrl;
    private String baseDn;
    private String bindDn;
    private boolean hasBindPassword;
    private String userSearchBase;
    private String userSearchFilter;
    private String emailAttribute;
    private String firstNameAttr;
    private String lastNameAttr;
    private String groupSearchBase;
    private String groupSearchFilter;
    private boolean autoProvision;
    private Long defaultRoleId;
    private String createdAt;
}
