package com.platform.model.dto.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureResponse {
    private Long id;
    private Long signerUserId;
    private String signerEmail;
    private Integer signOrder;
    private String signerStatus;
    private String signedAt;
    private String declinedAt;
    private String declineReason;
    private String signatureType;
    private Integer reminderCount;
}
