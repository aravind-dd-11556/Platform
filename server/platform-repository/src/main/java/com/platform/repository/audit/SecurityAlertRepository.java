package com.platform.repository.audit;

import com.platform.model.entity.SecurityAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface SecurityAlertRepository extends JpaRepository<SecurityAlert, Long>,
        JpaSpecificationExecutor<SecurityAlert> {

    long countByTenantIdAndStatusIn(Long tenantId, List<String> statuses);

    long countByTenantIdAndAlertTypeAndCreatedAtAfter(Long tenantId, String alertType, Instant since);

    long countByTenantIdAndAlertTypeAndUserIdAndStatusAndCreatedAtAfter(
            Long tenantId, String alertType, Long userId, String status, Instant since);
}
