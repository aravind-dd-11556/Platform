package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LicenseCreateRequest {
    private String licenseType; // PER_USER, PER_ORGANIZATION, FEATURE_BASED, USAGE_BASED, TRIAL, SUBSCRIPTION
    private String subscriptionTier; // STARTER, PROFESSIONAL, ENTERPRISE, CUSTOM
    private Long organizationId;
    private Instant startDate;
    private Instant endDate;
    private Integer maxUsers;
    private Integer maxStorageGb;
    private Long maxApiCallsPerMonth;
    private Map<String, Object> features;
    private Map<String, Object> pricing;
}
