package com.platform.model.dto.document;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class SignDocumentRequest {
    @NotBlank
    private String signatureData;
    @NotBlank
    private String signatureType;
}
