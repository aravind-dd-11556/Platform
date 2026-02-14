-- V20: Webhook Infrastructure for External Integrations
-- Phase 18, Sub-Phase 18.3

-- Webhook Endpoint (tenant-defined)
CREATE TABLE webhook_endpoint (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    url TEXT NOT NULL,
    secret VARCHAR(500), -- HMAC-SHA256 secret for signature validation
    events TEXT[], -- Array of event types: ['record.created', 'record.updated', etc.]
    entity_id BIGINT REFERENCES meta_entity_definition(id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    retry_config JSONB, -- {"max_retries": 3, "backoff": "exponential"}
    headers JSONB, -- Custom HTTP headers
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    updated_by BIGINT,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_webhook_endpoint_tenant ON webhook_endpoint(tenant_id, status);
CREATE INDEX idx_webhook_endpoint_entity ON webhook_endpoint(entity_id);
CREATE INDEX idx_webhook_endpoint_active ON webhook_endpoint(is_active, tenant_id);

-- Webhook Delivery Log
CREATE TABLE webhook_delivery (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    webhook_id BIGINT NOT NULL REFERENCES webhook_endpoint(id) ON DELETE CASCADE,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    request_headers JSONB,
    response_status INTEGER,
    response_body TEXT,
    response_time_ms INTEGER,
    delivery_status VARCHAR(50) NOT NULL, -- PENDING, SUCCESS, FAILED, RETRYING
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMP,
    error_message TEXT,
    delivered_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_webhook_delivery_webhook ON webhook_delivery(webhook_id, created_at DESC);
CREATE INDEX idx_webhook_delivery_status ON webhook_delivery(delivery_status, next_retry_at);
CREATE INDEX idx_webhook_delivery_tenant ON webhook_delivery(tenant_id, created_at DESC);
CREATE INDEX idx_webhook_delivery_retry ON webhook_delivery(delivery_status, next_retry_at) WHERE delivery_status = 'RETRYING';

-- Comments
COMMENT ON TABLE webhook_endpoint IS 'Tenant-defined webhook endpoints for external system integration';
COMMENT ON TABLE webhook_delivery IS 'Webhook delivery log with retry tracking';
COMMENT ON COLUMN webhook_endpoint.secret IS 'HMAC-SHA256 secret for request signature validation';
COMMENT ON COLUMN webhook_endpoint.events IS 'Array of event types this webhook subscribes to';
COMMENT ON COLUMN webhook_endpoint.retry_config IS 'Retry configuration: max_retries, backoff strategy';
COMMENT ON COLUMN webhook_delivery.delivery_status IS 'PENDING | SUCCESS | FAILED | RETRYING';
COMMENT ON COLUMN webhook_delivery.attempt_count IS 'Number of delivery attempts made';
COMMENT ON COLUMN webhook_delivery.next_retry_at IS 'Timestamp for next retry attempt (exponential backoff)';
