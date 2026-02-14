-- ============================================================================
-- V9: API Keys for Service-to-Service Authentication
-- Phase 9B: Advanced Auth & Identity
-- ============================================================================

CREATE TABLE api_key (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    name            VARCHAR(255) NOT NULL,
    key_prefix      VARCHAR(8) NOT NULL,
    key_hash        VARCHAR(500) NOT NULL,
    scopes          TEXT,
    ip_whitelist    TEXT,
    expires_at      TIMESTAMP,
    last_used_at    TIMESTAMP,
    usage_count     BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT fk_apikey_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_apikey_prefix_tenant UNIQUE (tenant_id, key_prefix)
);

CREATE INDEX idx_api_key_tenant ON api_key(tenant_id, status);
CREATE INDEX idx_api_key_prefix ON api_key(key_prefix);
