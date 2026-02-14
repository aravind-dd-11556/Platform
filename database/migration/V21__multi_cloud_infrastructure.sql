-- ============================================================================
-- V21: Multi-Cloud Infrastructure Abstraction Layer
-- ============================================================================
-- Purpose: Enable per-tenant cloud provider selection for storage, database,
--          messaging, and caching layers. Supports AWS, GCP, Azure, and
--          on-premise infrastructure.
-- ============================================================================

-- ============================================================================
-- Table: tenant_infrastructure_config
-- Stores per-tenant provider selection and configuration
-- ============================================================================
CREATE TABLE tenant_infrastructure_config (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,
    infrastructure_layer    VARCHAR(50) NOT NULL,  -- STORAGE, DATABASE, MESSAGING, CACHING
    provider_type           VARCHAR(50) NOT NULL,  -- AWS, GCP, AZURE, ON_PREMISE
    provider_config         JSONB NOT NULL,        -- Region, bucket/table names, endpoints
    is_active               BOOLEAN DEFAULT TRUE,
    is_default              BOOLEAN DEFAULT FALSE, -- One default per tenant per layer

    -- Audit fields
    status                  VARCHAR(20) DEFAULT 'ACTIVE',
    created_at              TIMESTAMP DEFAULT NOW(),
    updated_at              TIMESTAMP DEFAULT NOW(),
    created_by              BIGINT,
    updated_by              BIGINT
);

-- Partial unique index: Only one default config per tenant per layer
CREATE UNIQUE INDEX uq_tenant_layer_default
    ON tenant_infrastructure_config(tenant_id, infrastructure_layer)
    WHERE is_default = TRUE AND status <> 'DELETED';

-- Indexes for performance
CREATE INDEX idx_tenant_infra_config_tenant ON tenant_infrastructure_config(tenant_id, infrastructure_layer, is_active)
    WHERE status <> 'DELETED';
CREATE INDEX idx_tenant_infra_config_provider ON tenant_infrastructure_config(provider_type);

-- Comments
COMMENT ON TABLE tenant_infrastructure_config IS 'Per-tenant cloud provider configuration for storage, database, messaging, and caching';
COMMENT ON COLUMN tenant_infrastructure_config.infrastructure_layer IS 'Infrastructure layer: STORAGE, DATABASE, MESSAGING, CACHING';
COMMENT ON COLUMN tenant_infrastructure_config.provider_type IS 'Cloud provider: AWS, GCP, AZURE, ON_PREMISE';
COMMENT ON COLUMN tenant_infrastructure_config.provider_config IS 'Provider-specific configuration (region, bucket, credentials reference, etc.)';
COMMENT ON COLUMN tenant_infrastructure_config.is_default IS 'Whether this is the default provider for the tenant and layer';

-- ============================================================================
-- Table: infrastructure_credential_vault
-- Stores encrypted credentials separately from configuration (security best practice)
-- Supports credential rotation via key_version
-- ============================================================================
CREATE TABLE infrastructure_credential_vault (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,
    config_id               BIGINT REFERENCES tenant_infrastructure_config(id) ON DELETE CASCADE,

    -- Encrypted credential data
    credential_type         VARCHAR(50) NOT NULL,  -- ACCESS_KEY, SECRET_KEY, API_TOKEN, etc.
    encrypted_value         TEXT NOT NULL,         -- AES-256-GCM encrypted value (Base64)
    encryption_iv           VARCHAR(100) NOT NULL, -- Initialization vector for decryption
    key_version             INTEGER DEFAULT 1,     -- Supports key rotation

    -- Credential metadata
    expires_at              TIMESTAMP,             -- Optional expiration for temporary credentials
    last_rotated_at         TIMESTAMP,

    -- Audit fields
    status                  VARCHAR(20) DEFAULT 'ACTIVE',
    created_at              TIMESTAMP DEFAULT NOW(),
    updated_at              TIMESTAMP DEFAULT NOW(),
    created_by              BIGINT,
    updated_by              BIGINT,

    CONSTRAINT fk_credential_config FOREIGN KEY (config_id) REFERENCES tenant_infrastructure_config(id)
);

-- Indexes
CREATE INDEX idx_credential_vault_config ON infrastructure_credential_vault(config_id)
    WHERE status <> 'DELETED';
CREATE INDEX idx_credential_vault_tenant ON infrastructure_credential_vault(tenant_id)
    WHERE status <> 'DELETED';

-- Comments
COMMENT ON TABLE infrastructure_credential_vault IS 'Encrypted storage for cloud provider credentials with key rotation support';
COMMENT ON COLUMN infrastructure_credential_vault.credential_type IS 'Type of credential: ACCESS_KEY, SECRET_KEY, API_TOKEN, SERVICE_ACCOUNT_JSON, etc.';
COMMENT ON COLUMN infrastructure_credential_vault.encrypted_value IS 'AES-256-GCM encrypted credential value (Base64 encoded)';
COMMENT ON COLUMN infrastructure_credential_vault.encryption_iv IS 'Initialization vector for AES-GCM decryption (Base64 encoded)';
COMMENT ON COLUMN infrastructure_credential_vault.key_version IS 'Master key version used for encryption (supports key rotation)';

-- ============================================================================
-- Table: infrastructure_migration_log
-- Tracks file/data migrations between cloud providers
-- ============================================================================
CREATE TABLE infrastructure_migration_log (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,

    -- Migration metadata
    infrastructure_layer    VARCHAR(50) NOT NULL,  -- STORAGE, DATABASE, MESSAGING, CACHING
    source_provider         VARCHAR(50) NOT NULL,  -- FROM provider
    target_provider         VARCHAR(50) NOT NULL,  -- TO provider
    migration_type          VARCHAR(50) DEFAULT 'FULL', -- FULL, INCREMENTAL

    -- Progress tracking
    migration_status        VARCHAR(20) DEFAULT 'PENDING', -- PENDING, IN_PROGRESS, COMPLETED, FAILED, CANCELLED
    total_items             BIGINT DEFAULT 0,
    processed_items         BIGINT DEFAULT 0,
    failed_items            BIGINT DEFAULT 0,

    -- Error handling
    error_log               TEXT,                  -- JSON array of errors encountered
    retry_count             INTEGER DEFAULT 0,

    -- Timing
    started_at              TIMESTAMP,
    completed_at            TIMESTAMP,
    estimated_completion    TIMESTAMP,

    -- Audit fields
    created_at              TIMESTAMP DEFAULT NOW(),
    updated_at              TIMESTAMP DEFAULT NOW(),
    created_by              BIGINT,
    updated_by              BIGINT
);

-- Indexes
CREATE INDEX idx_migration_log_tenant ON infrastructure_migration_log(tenant_id, migration_status);
CREATE INDEX idx_migration_log_status ON infrastructure_migration_log(migration_status)
    WHERE migration_status IN ('PENDING', 'IN_PROGRESS');

-- Comments
COMMENT ON TABLE infrastructure_migration_log IS 'Tracks migrations of files/data between cloud providers';
COMMENT ON COLUMN infrastructure_migration_log.infrastructure_layer IS 'Which infrastructure layer is being migrated';
COMMENT ON COLUMN infrastructure_migration_log.migration_status IS 'Current migration status: PENDING, IN_PROGRESS, COMPLETED, FAILED, CANCELLED';
COMMENT ON COLUMN infrastructure_migration_log.error_log IS 'JSON array of errors encountered during migration';

-- ============================================================================
-- Seed Data: Default LOCAL configuration for tenant_id=1
-- ============================================================================
INSERT INTO tenant_infrastructure_config (
    tenant_id,
    infrastructure_layer,
    provider_type,
    provider_config,
    is_active,
    is_default,
    status,
    created_by
) VALUES (
    1, -- Default tenant
    'STORAGE',
    'ON_PREMISE',
    jsonb_build_object(
        'basePath', './data/files',
        'description', 'Local filesystem storage (default)',
        'maxFileSize', 104857600,
        'allowedExtensions', ARRAY['pdf', 'doc', 'docx', 'xls', 'xlsx', 'png', 'jpg', 'jpeg', 'gif', 'txt', 'csv']
    ),
    true,
    true,
    'ACTIVE',
    1 -- System user
) ON CONFLICT DO NOTHING;

-- Seed LOCAL database configuration (PostgreSQL)
INSERT INTO tenant_infrastructure_config (
    tenant_id,
    infrastructure_layer,
    provider_type,
    provider_config,
    is_active,
    is_default,
    status,
    created_by
) VALUES (
    1,
    'DATABASE',
    'ON_PREMISE',
    jsonb_build_object(
        'type', 'postgresql',
        'description', 'Local PostgreSQL database (default)',
        'schema', 'public'
    ),
    true,
    true,
    'ACTIVE',
    1
) ON CONFLICT DO NOTHING;

-- Seed LOCAL messaging configuration (Kafka)
INSERT INTO tenant_infrastructure_config (
    tenant_id,
    infrastructure_layer,
    provider_type,
    provider_config,
    is_active,
    is_default,
    status,
    created_by
) VALUES (
    1,
    'MESSAGING',
    'ON_PREMISE',
    jsonb_build_object(
        'type', 'kafka',
        'description', 'Local Kafka messaging (default)',
        'bootstrapServers', 'localhost:9094'
    ),
    true,
    true,
    'ACTIVE',
    1
) ON CONFLICT DO NOTHING;

-- Seed LOCAL caching configuration (Redis)
INSERT INTO tenant_infrastructure_config (
    tenant_id,
    infrastructure_layer,
    provider_type,
    provider_config,
    is_active,
    is_default,
    status,
    created_by
) VALUES (
    1,
    'CACHING',
    'ON_PREMISE',
    jsonb_build_object(
        'type', 'redis',
        'description', 'Local Redis cache (default)',
        'host', 'localhost',
        'port', 6379
    ),
    true,
    true,
    'ACTIVE',
    1
) ON CONFLICT DO NOTHING;

-- ============================================================================
-- License Feature Flags: Cloud Provider Access Control
-- Add cloud provider feature flags to default tenant's license (id=1)
-- ============================================================================
INSERT INTO license_feature_flag (tenant_id, license_id, feature_code, is_enabled, status, created_at, updated_at)
VALUES
    (1, 1, 'CLOUD_STORAGE_AWS', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_STORAGE_GCP', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_STORAGE_AZURE', true, 'ACTIVE', NOW(), NOW()),

    (1, 1, 'CLOUD_DATABASE_AWS', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_DATABASE_GCP', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_DATABASE_AZURE', true, 'ACTIVE', NOW(), NOW()),

    (1, 1, 'CLOUD_MESSAGING_AWS', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_MESSAGING_GCP', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_MESSAGING_AZURE', true, 'ACTIVE', NOW(), NOW()),

    (1, 1, 'CLOUD_CACHING_AWS', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_CACHING_GCP', true, 'ACTIVE', NOW(), NOW()),
    (1, 1, 'CLOUD_CACHING_AZURE', true, 'ACTIVE', NOW(), NOW())
ON CONFLICT DO NOTHING;

-- ============================================================================
-- END OF MIGRATION V21
-- ============================================================================
