package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.LicenseFeatureFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LicenseFeatureFlagRepository extends JpaRepository<LicenseFeatureFlag, Long> {

    Optional<LicenseFeatureFlag> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    Optional<LicenseFeatureFlag> findByLicenseIdAndFeatureCodeAndStatusNot(Long licenseId, String featureCode, String status);

    List<LicenseFeatureFlag> findAllByLicenseIdAndStatusNot(Long licenseId, String status);

    boolean existsByLicenseIdAndFeatureCodeAndIsEnabledAndStatusNot(Long licenseId, String featureCode, Boolean isEnabled, String status);

    boolean existsByLicenseIdAndFeatureCodeAndStatusNot(Long licenseId, String featureCode, String status);
}
