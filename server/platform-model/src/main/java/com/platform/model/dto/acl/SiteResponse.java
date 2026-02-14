package com.platform.model.dto.acl;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SiteResponse {

    private Long id;
    private Long orgId;
    private String name;
    private String address;
    private String city;
    private String country;
    private String timezone;
    private String status;
    private String createdAt;
}
