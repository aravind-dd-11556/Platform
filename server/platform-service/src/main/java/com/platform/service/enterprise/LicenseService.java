package com.platform.service.enterprise;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.common.exception.ValidationException;
import com.platform.model.entity.enterprise.License;
import com.platform.model.entity.enterprise.LicenseStatus;
import com.platform.model.entity.enterprise.LicenseUsage;
import com.platform.repository.enterprise.LicenseFeatureFlagRepository;
import com.platform.repository.enterprise.LicenseRepository;
import com.platform.repository.enterprise.LicenseUsageRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class LicenseService {

    private final LicenseRepository licenseRepository;
    private final LicenseUsageRepository licenseUsageRepository;
    private final LicenseFeatureFlagRepository featureFlagRepository;

    public License createLicense(Long organizationId, String licenseType, String subscriptionTier,
                                  Instant startDate, Instant endDate, Integer maxUsers, Integer maxStorageGb,
                                  Long maxApiCallsPerMonth, Map<String, Object> features, Map<String, Object> pricing) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        License license = License.builder()
                .tenantId(tenantId)
                .organizationId(organizationId)
                .licenseKey(generateLicenseKey(tenantId))
                .licenseType(com.platform.model.entity.enterprise.LicenseType.valueOf(licenseType))
                .subscriptionTier(subscriptionTier != null ? com.platform.model.entity.enterprise.SubscriptionTier.valueOf(subscriptionTier) : null)
                .licenseStatus(LicenseStatus.ACTIVE)
                .startDate(startDate != null ? startDate : Instant.now())
                .endDate(endDate)
                .maxUsers(maxUsers)
                .maxStorageGb(maxStorageGb)
                .maxApiCallsPerMonth(maxApiCallsPerMonth)
                .features(features)
                .pricing(pricing)
                .status(StatusConstants.ACTIVE)
                .createdBy(SecurityUtils.getCurrentUserId())
                .updatedBy(SecurityUtils.getCurrentUserId())
                .build();

        License saved = licenseRepository.save(license);
        log.info("Created license: id={}, key={}, type={}, tier={}", saved.getId(), saved.getLicenseKey(), licenseType, subscriptionTier);
        return saved;
    }

    public License updateLicense(Long id, String subscriptionTier, Instant endDate, Integer maxUsers,
                                  Integer maxStorageGb, Long maxApiCallsPerMonth, Map<String, Object> features) {
        License license = findEntity(id);

        if (subscriptionTier != null) {
            license.setSubscriptionTier(com.platform.model.entity.enterprise.SubscriptionTier.valueOf(subscriptionTier));
        }
        if (endDate != null) {
            license.setEndDate(endDate);
        }
        if (maxUsers != null) {
            license.setMaxUsers(maxUsers);
        }
        if (maxStorageGb != null) {
            license.setMaxStorageGb(maxStorageGb);
        }
        if (maxApiCallsPerMonth != null) {
            license.setMaxApiCallsPerMonth(maxApiCallsPerMonth);
        }
        if (features != null) {
            license.setFeatures(features);
        }

        license.setUpdatedBy(SecurityUtils.getCurrentUserId());
        License saved = licenseRepository.save(license);
        log.info("Updated license: id={}, tier={}", saved.getId(), subscriptionTier);
        return saved;
    }

    @Transactional(readOnly = true)
    public License getById(Long id) {
        return findEntity(id);
    }

    @Transactional(readOnly = true)
    public List<License> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return licenseRepository.findAllByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public List<License> listByOrganization(Long organizationId) {
        return licenseRepository.findAllByOrganizationIdAndStatusNot(organizationId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public License getByLicenseKey(String licenseKey) {
        return licenseRepository.findByLicenseKeyAndStatusNot(licenseKey, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("License not found with licenseKey: " + licenseKey));
    }

    public License activateLicense(Long id) {
        License license = findEntity(id);
        license.setLicenseStatus(LicenseStatus.ACTIVE);
        license.setUpdatedBy(SecurityUtils.getCurrentUserId());
        License saved = licenseRepository.save(license);
        log.info("Activated license: id={}, key={}", saved.getId(), saved.getLicenseKey());
        return saved;
    }

    public License suspendLicense(Long id, String reason) {
        License license = findEntity(id);
        license.setLicenseStatus(LicenseStatus.SUSPENDED);
        license.setUpdatedBy(SecurityUtils.getCurrentUserId());

        if (license.getMetadata() == null) {
            license.setMetadata(new java.util.HashMap<>());
        }
        license.getMetadata().put("suspensionReason", reason);
        license.getMetadata().put("suspendedAt", Instant.now().toString());

        License saved = licenseRepository.save(license);
        log.warn("Suspended license: id={}, key={}, reason={}", saved.getId(), saved.getLicenseKey(), reason);
        return saved;
    }

    public License cancelLicense(Long id) {
        License license = findEntity(id);
        license.setLicenseStatus(LicenseStatus.CANCELLED);
        license.setUpdatedBy(SecurityUtils.getCurrentUserId());

        if (license.getMetadata() == null) {
            license.setMetadata(new java.util.HashMap<>());
        }
        license.getMetadata().put("cancelledAt", Instant.now().toString());

        License saved = licenseRepository.save(license);
        log.info("Cancelled license: id={}, key={}", saved.getId(), saved.getLicenseKey());
        return saved;
    }

    @Scheduled(cron = "0 0 0 * * *") // Daily at midnight
    public void checkExpiry() {
        log.info("Running license expiry check...");
        List<License> expiringLicenses = licenseRepository.findExpiringLicenses(LicenseStatus.ACTIVE, Instant.now());

        for (License license : expiringLicenses) {
            license.setLicenseStatus(LicenseStatus.EXPIRED);
            license.setUpdatedBy(1L); // System user
            licenseRepository.save(license);
            log.warn("Expired license: id={}, key={}, endDate={}", license.getId(), license.getLicenseKey(), license.getEndDate());
        }

        log.info("License expiry check completed. Expired {} licenses.", expiringLicenses.size());
    }

    @Transactional(readOnly = true)
    public boolean isFeatureEnabled(String featureCode) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null || license.getLicenseStatus() != LicenseStatus.ACTIVE) {
            return false;
        }

        // Check in license.features JSONB
        if (license.getFeatures() != null && license.getFeatures().containsKey(featureCode)) {
            Object value = license.getFeatures().get(featureCode);
            if (value instanceof Boolean) {
                return (Boolean) value;
            }
        }

        // Check in license_feature_flag table
        return featureFlagRepository.existsByLicenseIdAndFeatureCodeAndIsEnabledAndStatusNot(
                license.getId(), featureCode, true, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public Long getRemainingQuota(String featureCode) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null) {
            return 0L;
        }

        // This is a placeholder - actual quota calculation depends on the feature type
        // For now, return a simple calculation
        return 1000L; // TODO: Implement actual quota calculation based on usage
    }

    public void recordUsage(LocalDate date, int activeUsers, long apiCalls, int recordsCreated, int recordsUpdated) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null) {
            log.warn("No active license found for tenant: {}", tenantId);
            return;
        }

        LicenseUsage usage = licenseUsageRepository.findByLicenseIdAndUsageDate(license.getId(), date)
                .orElse(LicenseUsage.builder()
                        .tenantId(tenantId)
                        .licenseId(license.getId())
                        .usageDate(date)
                        .build());

        usage.setActiveUsers(activeUsers);
        usage.setApiCalls(apiCalls);
        usage.setRecordsCreated(recordsCreated);
        usage.setRecordsUpdated(recordsUpdated);

        licenseUsageRepository.save(usage);
        log.debug("Recorded usage for license: id={}, date={}, users={}, apiCalls={}", license.getId(), date, activeUsers, apiCalls);
    }

    /**
     * Record API calls incrementally (called by UsageTrackingAspect).
     * This adds to existing API call count for the given date.
     */
    public void recordApiCalls(Long tenantId, LocalDate date, long apiCalls) {
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null) {
            log.debug("No active license found for tenant: {}, skipping API call tracking", tenantId);
            return;
        }

        LicenseUsage usage = licenseUsageRepository.findByLicenseIdAndUsageDate(license.getId(), date)
                .orElse(LicenseUsage.builder()
                        .tenantId(tenantId)
                        .licenseId(license.getId())
                        .usageDate(date)
                        .activeUsers(0)
                        .apiCalls(0L)
                        .recordsCreated(0)
                        .recordsUpdated(0)
                        .storageUsedGb(java.math.BigDecimal.ZERO)
                        .build());

        // Increment API calls
        usage.setApiCalls(usage.getApiCalls() + apiCalls);

        licenseUsageRepository.save(usage);
        log.debug("Incremented API calls for license: id={}, date={}, added={}, total={}",
                  license.getId(), date, apiCalls, usage.getApiCalls());
    }

    /**
     * Record record operations incrementally (called by UsageTrackingAspect).
     * This adds to existing record create/update counts for the given date.
     */
    public void recordRecordOperations(Long tenantId, LocalDate date, int recordsCreated, int recordsUpdated) {
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null) {
            log.debug("No active license found for tenant: {}, skipping record operation tracking", tenantId);
            return;
        }

        LicenseUsage usage = licenseUsageRepository.findByLicenseIdAndUsageDate(license.getId(), date)
                .orElse(LicenseUsage.builder()
                        .tenantId(tenantId)
                        .licenseId(license.getId())
                        .usageDate(date)
                        .activeUsers(0)
                        .apiCalls(0L)
                        .recordsCreated(0)
                        .recordsUpdated(0)
                        .storageUsedGb(java.math.BigDecimal.ZERO)
                        .build());

        // Increment record operations
        usage.setRecordsCreated(usage.getRecordsCreated() + recordsCreated);
        usage.setRecordsUpdated(usage.getRecordsUpdated() + recordsUpdated);

        licenseUsageRepository.save(usage);
        log.debug("Incremented record operations for license: id={}, date={}, created={}, updated={}",
                  license.getId(), date, recordsCreated, recordsUpdated);
    }

    @Transactional(readOnly = true)
    public List<LicenseUsage> getUsageReport(LocalDate startDate, LocalDate endDate) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null) {
            throw new EntityNotFoundException("No active license found for tenant: " + tenantId);
        }

        return licenseUsageRepository.findByLicenseIdAndUsageDateBetween(license.getId(), startDate, endDate);
    }

    @Transactional(readOnly = true)
    public boolean checkApiQuota() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null || license.getMaxApiCallsPerMonth() == null) {
            return true; // No quota limit
        }

        LocalDate startOfMonth = LocalDate.now().with(TemporalAdjusters.firstDayOfMonth());
        Long usedCalls = licenseUsageRepository.sumApiCallsForLicense(license.getId(), startOfMonth);

        return usedCalls < license.getMaxApiCallsPerMonth();
    }

    @Transactional(readOnly = true)
    public boolean checkStorageQuota() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null || license.getMaxStorageGb() == null) {
            return true; // No quota limit
        }

        LocalDate startOfMonth = LocalDate.now().with(TemporalAdjusters.firstDayOfMonth());
        Long usedStorage = licenseUsageRepository.sumStorageForLicense(license.getId(), startOfMonth);

        return usedStorage < license.getMaxStorageGb();
    }

    @Transactional(readOnly = true)
    public boolean checkUserQuota() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        License license = licenseRepository.findActiveLicenseByTenant(tenantId).orElse(null);

        if (license == null || license.getMaxUsers() == null) {
            return true; // No quota limit
        }

        // TODO: Implement actual user count from ACL system
        // For now, assume we're within quota
        return true;
    }

    private License findEntity(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return licenseRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("License", id));
    }

    private String generateLicenseKey(Long tenantId) {
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        long timestamp = System.currentTimeMillis() / 1000;
        return String.format("LIC-%d-%s-%d", tenantId, uuid, timestamp);
    }
}
