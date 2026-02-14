package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.LicenseUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface LicenseUsageRepository extends JpaRepository<LicenseUsage, Long> {

    List<LicenseUsage> findByLicenseIdAndUsageDateBetween(Long licenseId, LocalDate startDate, LocalDate endDate);

    List<LicenseUsage> findByTenantIdAndUsageDateBetween(Long tenantId, LocalDate startDate, LocalDate endDate);

    Optional<LicenseUsage> findByLicenseIdAndUsageDate(Long licenseId, LocalDate usageDate);

    @Query("SELECT lu FROM LicenseUsage lu WHERE lu.licenseId = :licenseId ORDER BY lu.usageDate DESC LIMIT 1")
    Optional<LicenseUsage> findLatestByLicenseId(@Param("licenseId") Long licenseId);

    @Query("SELECT COALESCE(SUM(lu.apiCalls), 0) FROM LicenseUsage lu WHERE lu.licenseId = :licenseId AND lu.usageDate >= :startDate")
    Long sumApiCallsForLicense(@Param("licenseId") Long licenseId, @Param("startDate") LocalDate startDate);

    @Query("SELECT COALESCE(SUM(lu.storageUsedGb), 0) FROM LicenseUsage lu WHERE lu.licenseId = :licenseId AND lu.usageDate >= :startDate")
    Long sumStorageForLicense(@Param("licenseId") Long licenseId, @Param("startDate") LocalDate startDate);
}
