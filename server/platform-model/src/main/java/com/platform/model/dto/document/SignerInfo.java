package com.platform.model.dto.document;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SignerInfo {
    @NotNull
    private Long userId;
    private String email;
    private Integer order;
}
