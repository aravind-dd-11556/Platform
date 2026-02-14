package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.License;
import com.platform.model.entity.enterprise.LicenseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface LicenseRepository extends JpaRepository<License, Long> {

    Optional<License> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    List<License> findAllByTenantIdAndStatusNot(Long tenantId, String status);

    List<License> findAllByOrganizationIdAndStatusNot(Long organizationId, String status);

    Optional<License> findByLicenseKeyAndStatusNot(String licenseKey, String status);

    @Query("SELECT l FROM License l WHERE l.licenseStatus = :status AND l.endDate < :currentDate AND l.status <> 'DELETED'")
    List<License> findExpiringLicenses(@Param("status") LicenseStatus status, @Param("currentDate") Instant currentDate);

    @Query("SELECT l FROM License l WHERE l.tenantId = :tenantId AND l.licenseStatus = 'ACTIVE' AND l.status <> 'DELETED'")
    Optional<License> findActiveLicenseByTenant(@Param("tenantId") Long tenantId);

    boolean existsByLicenseKeyAndStatusNot(String licenseKey, String status);
}
