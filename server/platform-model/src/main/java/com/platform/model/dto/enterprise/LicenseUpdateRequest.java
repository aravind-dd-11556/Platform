package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LicenseUpdateRequest {
    private String subscriptionTier;
    private Instant endDate;
    private Integer maxUsers;
    private Integer maxStorageGb;
    private Long maxApiCallsPerMonth;
    private Map<String, Object> features;
}
