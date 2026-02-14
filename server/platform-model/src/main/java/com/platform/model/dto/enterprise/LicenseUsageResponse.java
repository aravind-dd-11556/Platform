package com.platform.model.dto.enterprise;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LicenseUsageResponse {
    private LocalDate usageDate;
    private Integer activeUsers;
    private BigDecimal storageUsedGb;
    private Long apiCalls;
    private Integer recordsCreated;
    private Integer recordsUpdated;
}
