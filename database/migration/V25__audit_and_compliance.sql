-- Phase 21: Compliance, Monitoring & Audit
-- Centralized audit log, retention policies, and security alerts

-- 1. Centralized immutable audit log (app code must NEVER UPDATE or DELETE rows)
CREATE TABLE audit_log (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT,
    username        VARCHAR(255),
    action          VARCHAR(50) NOT NULL,
    category        VARCHAR(30) NOT NULL,
    resource_type   VARCHAR(50),
    resource_id     VARCHAR(100),
    description     TEXT,
    details         JSONB,
    ip_address      VARCHAR(45),
    user_agent      TEXT,
    correlation_id  VARCHAR(64),
    status          VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_log_tenant_created ON audit_log(tenant_id, created_at DESC);
CREATE INDEX idx_audit_log_tenant_action ON audit_log(tenant_id, action);
CREATE INDEX idx_audit_log_tenant_user ON audit_log(tenant_id, user_id);
CREATE INDEX idx_audit_log_tenant_category ON audit_log(tenant_id, category);
CREATE INDEX idx_audit_log_correlation ON audit_log(correlation_id) WHERE correlation_id IS NOT NULL;
CREATE INDEX idx_audit_log_resource ON audit_log(tenant_id, resource_type, resource_id);

-- 2. Per-tenant data retention configuration
CREATE TABLE audit_retention_policy (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL UNIQUE,
    audit_log_days  INTEGER NOT NULL DEFAULT 365,
    event_log_days  INTEGER NOT NULL DEFAULT 90,
    login_log_days  INTEGER NOT NULL DEFAULT 180,
    doc_log_days    INTEGER NOT NULL DEFAULT 365,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- 3. Security alerts for anomaly detection
CREATE TABLE security_alert (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    alert_type      VARCHAR(50) NOT NULL,
    severity        VARCHAR(20) NOT NULL,
    description     TEXT NOT NULL,
    details         JSONB,
    source_ip       VARCHAR(45),
    user_id         BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    resolved_by     BIGINT,
    resolved_at     TIMESTAMP WITH TIME ZONE,
    resolution_note TEXT,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_security_alert_tenant ON security_alert(tenant_id, created_at DESC);
CREATE INDEX idx_security_alert_status ON security_alert(tenant_id, status) WHERE status IN ('OPEN', 'ACKNOWLEDGED');
CREATE INDEX idx_security_alert_type ON security_alert(tenant_id, alert_type);

-- Seed default retention policy for tenant 1
INSERT INTO audit_retention_policy (tenant_id) VALUES (1);
