-- V22: Cross-Cutting Features — Comments, Notification Log, Import Jobs
-- Supports: Email/SMS multi-provider, Comments/Activity, CSV Import/Export

-- =============================================
-- 1. Comments on any record
-- =============================================
CREATE TABLE aux_comment (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    content         TEXT NOT NULL,
    content_type    VARCHAR(20) NOT NULL DEFAULT 'TEXT',
    is_internal     BOOLEAN NOT NULL DEFAULT FALSE,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT NOT NULL,
    updated_by      BIGINT
);

CREATE INDEX idx_comment_tenant_entity_record ON aux_comment(tenant_id, entity_id, record_id)
    WHERE status <> 'DELETED';
CREATE INDEX idx_comment_parent ON aux_comment(parent_id)
    WHERE parent_id IS NOT NULL;

-- =============================================
-- 2. Notification log (email/SMS audit trail)
-- =============================================
CREATE TABLE aux_notification_log (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    channel         VARCHAR(20) NOT NULL,
    provider        VARCHAR(30),
    recipient       VARCHAR(500) NOT NULL,
    subject         VARCHAR(500),
    body            TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message   TEXT,
    provider_id     VARCHAR(255),
    entity_id       BIGINT,
    record_id       BIGINT,
    metadata        JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT
);

CREATE INDEX idx_notif_log_tenant ON aux_notification_log(tenant_id, created_at DESC);
CREATE INDEX idx_notif_log_entity_record ON aux_notification_log(tenant_id, entity_id, record_id)
    WHERE entity_id IS NOT NULL;

-- =============================================
-- 3. Bulk import job tracking
-- =============================================
CREATE TABLE aux_import_job (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    file_name       VARCHAR(500) NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    total_rows      INTEGER NOT NULL DEFAULT 0,
    processed_rows  INTEGER NOT NULL DEFAULT 0,
    success_rows    INTEGER NOT NULL DEFAULT 0,
    error_rows      INTEGER NOT NULL DEFAULT 0,
    error_details   JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    completed_at    TIMESTAMP,
    created_by      BIGINT NOT NULL
);

CREATE INDEX idx_import_job_tenant ON aux_import_job(tenant_id, created_at DESC);

-- =============================================
-- 4. Seed EMAIL and SMS infrastructure configs
-- =============================================
INSERT INTO tenant_infrastructure_config (tenant_id, infrastructure_layer, provider_type, provider_config, is_active, is_default, created_at, updated_at)
VALUES
(1, 'EMAIL', 'ON_PREMISE', '{"host":"localhost","port":1025,"fromAddress":"noreply@platform.local","fromName":"Platform","useTls":false}'::jsonb, true, true, NOW(), NOW()),
(1, 'SMS', 'ON_PREMISE', '{"provider":"log","fromNumber":"+10000000000"}'::jsonb, true, true, NOW(), NOW());

-- =============================================
-- 5. License feature flags for cloud email/SMS
-- =============================================
INSERT INTO license_feature_flag (tenant_id, license_id, feature_code, is_enabled, created_at, updated_at) VALUES
(1, 1, 'CLOUD_EMAIL_AWS', true, NOW(), NOW()),
(1, 1, 'CLOUD_EMAIL_GCP', true, NOW(), NOW()),
(1, 1, 'CLOUD_EMAIL_AZURE', true, NOW(), NOW()),
(1, 1, 'CLOUD_SMS_AWS', true, NOW(), NOW()),
(1, 1, 'CLOUD_SMS_GCP', true, NOW(), NOW()),
(1, 1, 'CLOUD_SMS_AZURE', true, NOW(), NOW());
