-- V19: Enterprise Features - License Management, Portals, and Sandboxes
-- Phase 17: Adds multi-tier subscriptions, custom portals, and sandbox environments

-- 1. License (subscription tier)
CREATE TABLE license (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    organization_id BIGINT REFERENCES organization(id),
    license_key VARCHAR(255) NOT NULL UNIQUE,
    license_type VARCHAR(50) NOT NULL, -- PER_USER, PER_ORGANIZATION, FEATURE_BASED, USAGE_BASED, TRIAL, SUBSCRIPTION
    subscription_tier VARCHAR(50), -- STARTER, PROFESSIONAL, ENTERPRISE, CUSTOM
    license_status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, EXPIRED, SUSPENDED, CANCELLED
    start_date TIMESTAMP NOT NULL,
    end_date TIMESTAMP,
    max_users INTEGER,
    max_storage_gb INTEGER,
    max_api_calls_per_month BIGINT,
    features JSONB, -- {"customBranding": true, "advancedReporting": true, ...}
    pricing JSONB, -- {"amount": 999.99, "currency": "USD", "billing_period": "MONTHLY"}
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    updated_by BIGINT,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_license_tenant ON license(tenant_id, status);
CREATE INDEX idx_license_org ON license(organization_id);
CREATE INDEX idx_license_key ON license(license_key);
CREATE INDEX idx_license_expiry ON license(end_date) WHERE license_status = 'ACTIVE';

-- 2. License Usage Tracking
CREATE TABLE license_usage (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    license_id BIGINT NOT NULL REFERENCES license(id),
    usage_date DATE NOT NULL,
    active_users INTEGER NOT NULL DEFAULT 0,
    storage_used_gb NUMERIC(10,2) NOT NULL DEFAULT 0,
    api_calls BIGINT NOT NULL DEFAULT 0,
    records_created INTEGER NOT NULL DEFAULT 0,
    records_updated INTEGER NOT NULL DEFAULT 0,
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_license_usage_license ON license_usage(license_id, usage_date DESC);
CREATE INDEX idx_license_usage_tenant ON license_usage(tenant_id, usage_date DESC);
CREATE UNIQUE INDEX idx_license_usage_daily ON license_usage(license_id, usage_date);

-- 3. License Feature Flags (granular features per license)
CREATE TABLE license_feature_flag (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    license_id BIGINT NOT NULL REFERENCES license(id),
    feature_code VARCHAR(100) NOT NULL, -- CUSTOM_BRANDING, ADVANCED_REPORTS, GRAPHQL_API, SANDBOX, PORTALS, etc.
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quota INTEGER, -- null = unlimited
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_feature_flag_license ON license_feature_flag(license_id, status);
CREATE UNIQUE INDEX idx_feature_flag_code ON license_feature_flag(license_id, feature_code) WHERE status <> 'DELETED';

-- 4. Portal Configuration
CREATE TABLE portal (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    organization_id BIGINT REFERENCES organization(id),
    portal_type VARCHAR(50) NOT NULL, -- CUSTOMER, PARTNER, ADMIN, DEVELOPER, VENDOR
    portal_name VARCHAR(255) NOT NULL,
    portal_slug VARCHAR(255) NOT NULL,
    custom_domain VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    branding JSONB, -- {"logo": "url", "primaryColor": "#...", "customCSS": "..."}
    auth_config JSONB, -- {"allowRegistration": true, "mfaRequired": false, "ssoProviders": [...]}
    features JSONB, -- {"showDocuments": true, "showReports": false, ...}
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    updated_by BIGINT,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_portal_tenant ON portal(tenant_id, status);
CREATE INDEX idx_portal_org ON portal(organization_id);
CREATE UNIQUE INDEX idx_portal_slug ON portal(tenant_id, portal_slug) WHERE status <> 'DELETED';
CREATE UNIQUE INDEX idx_portal_domain ON portal(custom_domain) WHERE custom_domain IS NOT NULL AND status <> 'DELETED';

-- 5. Portal User Access
CREATE TABLE portal_user (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    portal_id BIGINT NOT NULL REFERENCES portal(id),
    user_id BIGINT NOT NULL,
    access_level VARCHAR(50) NOT NULL DEFAULT 'VIEWER', -- VIEWER, CONTRIBUTOR, ADMIN
    granted_at TIMESTAMP NOT NULL DEFAULT NOW(),
    granted_by BIGINT,
    last_accessed_at TIMESTAMP,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_portal_user_portal ON portal_user(portal_id, status);
CREATE INDEX idx_portal_user_user ON portal_user(user_id, status);
CREATE UNIQUE INDEX idx_portal_user_unique ON portal_user(portal_id, user_id) WHERE status <> 'DELETED';

-- 6. Portal Feature Access
CREATE TABLE portal_feature_access (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    portal_id BIGINT NOT NULL REFERENCES portal(id),
    feature_code VARCHAR(100) NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_portal_feature_portal ON portal_feature_access(portal_id, status);
CREATE UNIQUE INDEX idx_portal_feature_code ON portal_feature_access(portal_id, feature_code) WHERE status <> 'DELETED';

-- 7. Sandbox Environment
CREATE TABLE sandbox (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    organization_id BIGINT REFERENCES organization(id),
    sandbox_type VARCHAR(50) NOT NULL, -- DEVELOPMENT, TESTING, STAGING, DEMO
    sandbox_name VARCHAR(255) NOT NULL,
    sandbox_slug VARCHAR(255) NOT NULL,
    source_tenant_id BIGINT, -- copied from which tenant (null = fresh)
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    auto_reset_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    reset_interval_days INTEGER,
    last_reset_at TIMESTAMP,
    expires_at TIMESTAMP,
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by BIGINT,
    updated_by BIGINT,
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_sandbox_tenant ON sandbox(tenant_id, status);
CREATE INDEX idx_sandbox_org ON sandbox(organization_id);
CREATE UNIQUE INDEX idx_sandbox_slug ON sandbox(tenant_id, sandbox_slug) WHERE status <> 'DELETED';
CREATE INDEX idx_sandbox_expiry ON sandbox(expires_at) WHERE is_active = TRUE;

-- 8. Sandbox Configuration
CREATE TABLE sandbox_config (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    sandbox_id BIGINT NOT NULL REFERENCES sandbox(id),
    config_key VARCHAR(255) NOT NULL,
    config_value TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_sandbox_config_sandbox ON sandbox_config(sandbox_id, status);
CREATE UNIQUE INDEX idx_sandbox_config_key ON sandbox_config(sandbox_id, config_key) WHERE status <> 'DELETED';

-- 9. Sandbox Promotion Log (promote sandbox data to production)
CREATE TABLE sandbox_promotion (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    sandbox_id BIGINT NOT NULL REFERENCES sandbox(id),
    target_tenant_id BIGINT NOT NULL,
    promotion_type VARCHAR(50) NOT NULL, -- FULL, PARTIAL, SCHEMA_ONLY, DATA_ONLY
    entities_promoted TEXT[], -- entity IDs or names
    records_promoted INTEGER,
    promotion_status VARCHAR(50) NOT NULL, -- PENDING, IN_PROGRESS, COMPLETED, FAILED, ROLLED_BACK
    error_message TEXT,
    promoted_by BIGINT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    metadata JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    version INTEGER NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_sandbox_promotion_sandbox ON sandbox_promotion(sandbox_id);
CREATE INDEX idx_sandbox_promotion_target ON sandbox_promotion(target_tenant_id);
CREATE INDEX idx_sandbox_promotion_status ON sandbox_promotion(promotion_status, created_at DESC);
