package com.platform.model.dto.acl;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SiteRequest {

    @NotBlank(message = "Site name is required")
    private String name;

    private String address;
    private String city;
    private String country;
    private String timezone;
}
