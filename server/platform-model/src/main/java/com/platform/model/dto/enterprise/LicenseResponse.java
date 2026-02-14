package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LicenseResponse {
    private Long id;
    private String licenseKey;
    private String licenseType;
    private String subscriptionTier;
    private String licenseStatus;
    private Long organizationId;
    private Instant startDate;
    private Instant endDate;
    private Integer maxUsers;
    private Integer maxStorageGb;
    private Long maxApiCallsPerMonth;
    private Map<String, Object> features;
    private Map<String, Object> pricing;
    private Instant createdAt;
    private Instant updatedAt;
}
