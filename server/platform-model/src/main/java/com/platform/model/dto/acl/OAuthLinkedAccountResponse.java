package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OAuthLinkedAccountResponse {

    private Long id;
    private String providerName;
    private String providerEmail;
    private String providerNameAttr;
    private String linkedAt;
}
