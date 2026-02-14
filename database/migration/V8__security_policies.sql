-- ============================================================================
-- V8: Security Policies and Login Attempt Tracking
-- Phase 9A: Advanced Auth & Identity
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. SECURITY_POLICY (per-tenant password and login configuration)
-- ---------------------------------------------------------------------------
CREATE TABLE security_policy (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL UNIQUE,
    min_password_length     INTEGER NOT NULL DEFAULT 8,
    require_uppercase       BOOLEAN NOT NULL DEFAULT TRUE,
    require_lowercase       BOOLEAN NOT NULL DEFAULT TRUE,
    require_digit           BOOLEAN NOT NULL DEFAULT TRUE,
    require_special_char    BOOLEAN NOT NULL DEFAULT FALSE,
    password_expiry_days    INTEGER DEFAULT NULL,
    password_history_count  INTEGER NOT NULL DEFAULT 3,
    max_login_attempts      INTEGER NOT NULL DEFAULT 5,
    lockout_duration_mins   INTEGER NOT NULL DEFAULT 30,
    session_timeout_mins    INTEGER NOT NULL DEFAULT 1440,
    ip_whitelist            JSONB,
    ip_blacklist            JSONB,
    created_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by              BIGINT,
    updated_by              BIGINT
);

-- ---------------------------------------------------------------------------
-- 2. LOGIN_ATTEMPT (track login successes/failures for lockout)
-- ---------------------------------------------------------------------------
CREATE TABLE login_attempt (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    username        VARCHAR(255) NOT NULL,
    ip_address      VARCHAR(45),
    user_agent      TEXT,
    success         BOOLEAN NOT NULL,
    failure_reason  VARCHAR(100),
    attempted_at    TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_login_attempt_lookup ON login_attempt(tenant_id, username, attempted_at DESC);
CREATE INDEX idx_login_attempt_ip ON login_attempt(ip_address, attempted_at DESC);

-- ---------------------------------------------------------------------------
-- 3. PASSWORD_HISTORY (prevent password reuse)
-- ---------------------------------------------------------------------------
CREATE TABLE password_history (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    password_hash   VARCHAR(500) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_ph_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE
);

CREATE INDEX idx_password_history_user ON password_history(user_id, created_at DESC);

-- ---------------------------------------------------------------------------
-- 4. Add lockout and MFA columns to acl_user
-- ---------------------------------------------------------------------------
ALTER TABLE acl_user ADD COLUMN failed_login_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE acl_user ADD COLUMN locked_until TIMESTAMP;
ALTER TABLE acl_user ADD COLUMN password_changed_at TIMESTAMP;
ALTER TABLE acl_user ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE acl_user ADD COLUMN mfa_secret VARCHAR(500);
ALTER TABLE acl_user ADD COLUMN mfa_backup_codes TEXT;

-- ---------------------------------------------------------------------------
-- 5. Seed default security policy for tenant 1
-- ---------------------------------------------------------------------------
INSERT INTO security_policy (tenant_id, min_password_length, require_uppercase, require_lowercase, require_digit)
VALUES (1, 8, TRUE, TRUE, TRUE);
