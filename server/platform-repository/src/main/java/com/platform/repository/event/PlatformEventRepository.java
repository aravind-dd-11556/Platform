package com.platform.repository.event;

import com.platform.model.entity.PlatformEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PlatformEventRepository extends JpaRepository<PlatformEvent, UUID>,
        JpaSpecificationExecutor<PlatformEvent> {

    List<PlatformEvent> findByEventStatusInAndRetryCountLessThanOrderByCreatedAtAsc(
            List<String> statuses, int maxRetries);

    @Query("SELECT e.eventType, COUNT(e) FROM PlatformEvent e " +
            "WHERE e.tenantId = :tenantId GROUP BY e.eventType ORDER BY COUNT(e) DESC")
    List<Object[]> countByTenantIdGroupByEventType(@Param("tenantId") Long tenantId);
}
