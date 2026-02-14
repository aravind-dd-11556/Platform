package com.platform.repository.webhook;

import com.platform.model.entity.webhook.WebhookEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebhookEndpointRepository extends JpaRepository<WebhookEndpoint, Long> {

    /**
     * Find all active webhooks for a tenant
     */
    List<WebhookEndpoint> findByTenantIdAndStatusNot(Long tenantId, String status);

    /**
     * Find webhook by ID and tenant (for authorization)
     */
    Optional<WebhookEndpoint> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    /**
     * Find active webhooks matching event type and entity
     * Used to trigger webhooks on domain events
     */
    @Query(value = """
        SELECT * FROM webhook_endpoint w
        WHERE w.tenant_id = :tenantId
        AND w.is_active = true
        AND w.status <> 'DELETED'
        AND :eventType = ANY(w.events)
        AND (w.entity_id IS NULL OR w.entity_id = :entityId)
        ORDER BY w.created_at ASC
        """, nativeQuery = true)
    List<WebhookEndpoint> findActiveByEventAndEntity(
        @Param("tenantId") Long tenantId,
        @Param("eventType") String eventType,
        @Param("entityId") Long entityId
    );

    /**
     * Find active webhooks for a specific event type (all entities)
     */
    @Query(value = """
        SELECT * FROM webhook_endpoint w
        WHERE w.tenant_id = :tenantId
        AND w.is_active = true
        AND w.status <> 'DELETED'
        AND :eventType = ANY(w.events)
        ORDER BY w.created_at ASC
        """, nativeQuery = true)
    List<WebhookEndpoint> findActiveByEvent(
        @Param("tenantId") Long tenantId,
        @Param("eventType") String eventType
    );

    /**
     * Count active webhooks for a tenant
     */
    Long countByTenantIdAndIsActiveTrueAndStatusNot(Long tenantId, String status);
}
