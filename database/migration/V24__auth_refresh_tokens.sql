-- V24: Refresh token rotation with family-based theft detection

CREATE TABLE acl_refresh_token (
    id                 BIGSERIAL       PRIMARY KEY,
    tenant_id          BIGINT          NOT NULL,
    user_id            BIGINT          NOT NULL REFERENCES acl_user(id) ON DELETE CASCADE,
    token_hash         VARCHAR(64)     NOT NULL,
    family_id          UUID            NOT NULL,
    expires_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked            BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    revoked_at         TIMESTAMP WITH TIME ZONE,
    replaced_by_id     BIGINT          REFERENCES acl_refresh_token(id),
    session_started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- Primary lookup by token hash
CREATE INDEX idx_refresh_token_hash ON acl_refresh_token(token_hash);

-- Revoke entire family on theft detection
CREATE INDEX idx_refresh_token_family ON acl_refresh_token(family_id);

-- Cleanup and logout-everywhere queries
CREATE INDEX idx_refresh_token_tenant_user ON acl_refresh_token(tenant_id, user_id);

-- Find active (non-revoked, non-expired) tokens for a user
CREATE INDEX idx_refresh_token_active ON acl_refresh_token(user_id, revoked, expires_at);
