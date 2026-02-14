package com.platform.model.dto.acl;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequest {

    @Size(max = 255)
    private String firstName;

    @Size(max = 255)
    private String lastName;

    @Size(max = 50)
    private String phone;

    @Size(max = 1000)
    private String avatarUrl;

    @Size(max = 10)
    private String locale;

    @Size(max = 50)
    private String timezone;
}
