package com.platform.model.dto.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureRequestResponse {
    private Long id;
    private Long documentId;
    private String documentName;
    private Long requesterId;
    private String title;
    private String message;
    private String signingType;
    private String requestStatus;
    private String expiresAt;
    private String completedAt;
    private List<SignatureResponse> signatures;
    private String createdAt;
    private String updatedAt;
}
