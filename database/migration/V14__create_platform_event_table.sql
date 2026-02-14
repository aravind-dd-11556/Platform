-- Phase 11: Event System — Outbox / Event Store
CREATE TABLE platform_event (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT,
    event_type      VARCHAR(100) NOT NULL,
    event_status    VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    source          VARCHAR(100) NOT NULL,
    entity_id       BIGINT,
    record_id       BIGINT,
    payload         JSONB,
    metadata        JSONB,
    correlation_id  UUID,
    kafka_topic     VARCHAR(100),
    error_message   TEXT,
    retry_count     INT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMP,
    version         INT NOT NULL DEFAULT 1
);

CREATE INDEX idx_pe_tenant_type ON platform_event (tenant_id, event_type);
CREATE INDEX idx_pe_status ON platform_event (event_status) WHERE event_status IN ('PENDING', 'FAILED');
CREATE INDEX idx_pe_created ON platform_event (tenant_id, created_at DESC);
CREATE INDEX idx_pe_entity ON platform_event (tenant_id, entity_id, record_id);
