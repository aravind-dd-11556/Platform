package com.platform.service.enterprise;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.entity.enterprise.License;
import com.platform.model.entity.enterprise.LicenseFeatureFlag;
import com.platform.model.entity.enterprise.LicenseStatus;
import com.platform.repository.enterprise.LicenseFeatureFlagRepository;
import com.platform.repository.enterprise.LicenseRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class LicenseFeatureService {

    private final LicenseFeatureFlagRepository featureFlagRepository;
    private final LicenseRepository licenseRepository;

    public LicenseFeatureFlag enableFeature(Long licenseId, String featureCode, Integer quota) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Verify license exists and belongs to tenant
        License license = licenseRepository.findByIdAndTenantIdAndStatusNot(licenseId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("License", licenseId));

        // Check if feature already exists
        if (featureFlagRepository.existsByLicenseIdAndFeatureCodeAndStatusNot(licenseId, featureCode, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("LicenseFeatureFlag", "featureCode", featureCode);
        }

        LicenseFeatureFlag featureFlag = LicenseFeatureFlag.builder()
                .tenantId(tenantId)
                .licenseId(licenseId)
                .featureCode(featureCode)
                .isEnabled(true)
                .quota(quota)
                .status(StatusConstants.ACTIVE)
                .build();

        LicenseFeatureFlag saved = featureFlagRepository.save(featureFlag);
        log.info("Enabled feature: licenseId={}, featureCode={}, quota={}", licenseId, featureCode, quota);
        return saved;
    }

    public void disableFeature(Long licenseId, String featureCode) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        LicenseFeatureFlag featureFlag = featureFlagRepository.findByLicenseIdAndFeatureCodeAndStatusNot(licenseId, featureCode, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("LicenseFeatureFlag not found with featureCode: " + featureCode));

        featureFlag.setIsEnabled(false);
        featureFlagRepository.save(featureFlag);
        log.info("Disabled feature: licenseId={}, featureCode={}", licenseId, featureCode);
    }

    @Transactional(readOnly = true)
    public List<LicenseFeatureFlag> listFeatures(Long licenseId) {
        return featureFlagRepository.findAllByLicenseIdAndStatusNot(licenseId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public boolean checkFeature(String featureCode) {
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

    public LicenseFeatureFlag updateFeatureQuota(Long licenseId, String featureCode, Integer quota) {
        LicenseFeatureFlag featureFlag = featureFlagRepository.findByLicenseIdAndFeatureCodeAndStatusNot(licenseId, featureCode, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("LicenseFeatureFlag not found with featureCode: " + featureCode));

        featureFlag.setQuota(quota);
        LicenseFeatureFlag saved = featureFlagRepository.save(featureFlag);
        log.info("Updated feature quota: licenseId={}, featureCode={}, quota={}", licenseId, featureCode, quota);
        return saved;
    }

    @Transactional(readOnly = true)
    public LicenseFeatureFlag getFeature(Long licenseId, String featureCode) {
        return featureFlagRepository.findByLicenseIdAndFeatureCodeAndStatusNot(licenseId, featureCode, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("LicenseFeatureFlag not found with featureCode: " + featureCode));
    }

    public void deleteFeature(Long licenseId, String featureCode) {
        LicenseFeatureFlag featureFlag = featureFlagRepository.findByLicenseIdAndFeatureCodeAndStatusNot(licenseId, featureCode, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("LicenseFeatureFlag not found with featureCode: " + featureCode));

        featureFlag.setStatus(StatusConstants.DELETED);
        featureFlagRepository.save(featureFlag);
        log.info("Deleted feature: licenseId={}, featureCode={}", licenseId, featureCode);
    }
}
