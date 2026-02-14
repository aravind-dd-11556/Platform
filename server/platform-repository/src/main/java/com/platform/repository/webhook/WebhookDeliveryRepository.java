package com.platform.repository.webhook;

import com.platform.model.entity.webhook.WebhookDelivery;
import com.platform.model.entity.webhook.WebhookDelivery.DeliveryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface WebhookDeliveryRepository extends JpaRepository<WebhookDelivery, Long> {

    /**
     * Find deliveries for a specific webhook (paginated)
     */
    Page<WebhookDelivery> findByWebhookIdOrderByCreatedAtDesc(Long webhookId, Pageable pageable);

    /**
     * Find deliveries for a tenant (paginated)
     */
    Page<WebhookDelivery> findByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

    /**
     * Find pending retries that are due for execution
     * Used by scheduled retry job
     */
    @Query("""
        SELECT d FROM WebhookDelivery d
        WHERE d.deliveryStatus = :status
        AND d.nextRetryAt <= :now
        ORDER BY d.nextRetryAt ASC
        """)
    List<WebhookDelivery> findPendingRetries(
        @Param("status") DeliveryStatus status,
        @Param("now") Instant now
    );

    /**
     * Count deliveries by status for a webhook
     */
    Long countByWebhookIdAndDeliveryStatus(Long webhookId, DeliveryStatus status);

    /**
     * Get recent failed deliveries for monitoring
     */
    @Query("""
        SELECT d FROM WebhookDelivery d
        WHERE d.tenantId = :tenantId
        AND d.deliveryStatus = 'FAILED'
        AND d.createdAt >= :since
        ORDER BY d.createdAt DESC
        """)
    List<WebhookDelivery> findRecentFailures(
        @Param("tenantId") Long tenantId,
        @Param("since") Instant since,
        Pageable pageable
    );

    /**
     * Get delivery statistics for a webhook
     */
    @Query("""
        SELECT d.deliveryStatus, COUNT(d)
        FROM WebhookDelivery d
        WHERE d.webhookId = :webhookId
        AND d.createdAt >= :since
        GROUP BY d.deliveryStatus
        """)
    List<Object[]> getDeliveryStats(
        @Param("webhookId") Long webhookId,
        @Param("since") Instant since
    );
}
