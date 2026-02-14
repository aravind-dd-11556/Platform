package com.platform.model.dto.document;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SignatureRequestCreateRequest {
    @NotNull
    private Long documentId;
    private String title;
    private String message;
    private String signingType;
    private Integer expiresInDays;
    @NotEmpty
    private List<SignerInfo> signers;
}
