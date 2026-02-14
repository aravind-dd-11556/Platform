package com.platform.repository.notification;

import com.platform.model.entity.NotificationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    Page<NotificationLog> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    Page<NotificationLog> findByTenantIdAndChannelOrderByCreatedAtDesc(Long tenantId, String channel, Pageable pageable);

    Page<NotificationLog> findByTenantIdAndEntityIdAndRecordIdOrderByCreatedAtDesc(
            Long tenantId, Long entityId, Long recordId, Pageable pageable);
}
