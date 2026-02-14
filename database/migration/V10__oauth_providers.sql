-- Phase 9D: OAuth 2.0 Social Login
CREATE TABLE oauth_provider_config (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    provider_name   VARCHAR(50) NOT NULL,
    client_id       VARCHAR(500) NOT NULL,
    client_secret   VARCHAR(1000) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    scopes          TEXT,
    extra_config    JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    CONSTRAINT uq_oauth_provider_tenant UNIQUE (tenant_id, provider_name)
);

CREATE TABLE oauth_linked_account (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    user_id             BIGINT NOT NULL REFERENCES acl_user(id) ON DELETE CASCADE,
    provider_name       VARCHAR(50) NOT NULL,
    provider_user_id    VARCHAR(500) NOT NULL,
    provider_email      VARCHAR(255),
    provider_name_attr  VARCHAR(255),
    access_token        TEXT,
    refresh_token       TEXT,
    token_expires_at    TIMESTAMP,
    linked_at           TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_oauth_linked UNIQUE (tenant_id, provider_name, provider_user_id)
);
CREATE INDEX idx_oauth_linked_user ON oauth_linked_account(user_id);

-- Allow password-less users (OAuth-only)
ALTER TABLE acl_user ALTER COLUMN password_hash DROP NOT NULL;
