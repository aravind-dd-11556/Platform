-- ============================================================================
-- V29: Production Performance Indexes
-- Fixes CRITICAL and HIGH severity issues from production-readiness audit.
--
-- NOTE: Uses regular CREATE INDEX (not CONCURRENTLY) for Flyway compatibility.
-- On a fresh/small database this is instantaneous.
-- For large production databases, run these manually with CONCURRENTLY after deployment.
-- ============================================================================

-- ============================================================================
-- SECTION 1: PARTIAL INDEXES FOR SOFT-DELETE FILTERING (CRITICAL)
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_data_entity_active
    ON data_entity(tenant_id, entity_id, status)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_list
    ON data_entity(tenant_id, entity_id, created_at DESC)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_owner
    ON data_entity(tenant_id, entity_id, created_by)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_meta_entity_def_active
    ON meta_entity_definition(tenant_id, status)
    WHERE status != 'DELETED';

-- bigint_02 = entityDefinitionId FK
CREATE INDEX IF NOT EXISTS idx_meta_field_def_entity
    ON meta_field_definition(tenant_id, bigint_02, status)
    WHERE status != 'DELETED';

-- meta_ui_config = MetaView entity (bigint_01 = entityDefinitionId FK)
CREATE INDEX IF NOT EXISTS idx_meta_ui_config_entity
    ON meta_ui_config(tenant_id, bigint_01, status)
    WHERE status != 'DELETED';

-- acl_user: direct columns (email/username), not EAV
CREATE INDEX IF NOT EXISTS idx_acl_user_tenant_status
    ON acl_user(tenant_id, status)
    WHERE status != 'DELETED';

-- acl_role: direct role_name column; add tenant+status partial index
CREATE INDEX IF NOT EXISTS idx_acl_role_tenant_status
    ON acl_role(tenant_id, status)
    WHERE status != 'DELETED';

-- ============================================================================
-- SECTION 2: EAV FILTER COLUMN INDEXES (CRITICAL)
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_data_entity_text01
    ON data_entity(tenant_id, entity_id, text_01)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_text02
    ON data_entity(tenant_id, entity_id, text_02)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_text03
    ON data_entity(tenant_id, entity_id, text_03)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_bigint01
    ON data_entity(tenant_id, entity_id, bigint_01)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_bigint02
    ON data_entity(tenant_id, entity_id, bigint_02)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_bigint03
    ON data_entity(tenant_id, entity_id, bigint_03)
    WHERE status != 'DELETED';

-- ============================================================================
-- SECTION 3: SEARCH INDEX (CRITICAL — pg_trgm enabled in V28)
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_search_index_fts
    ON aux_search_index USING GIN(search_text)
    WHERE search_text IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_search_index_record
    ON aux_search_index(tenant_id, entity_id, record_id);

CREATE INDEX IF NOT EXISTS idx_search_index_raw_trgm
    ON aux_search_index USING GIN(raw_text gin_trgm_ops)
    WHERE raw_text IS NOT NULL;

-- ============================================================================
-- SECTION 4: FOREIGN KEY INDEXES (HIGH)
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_data_entity_entity_id
    ON data_entity(entity_id);

CREATE INDEX IF NOT EXISTS idx_data_entity_tenant_id
    ON data_entity(tenant_id);

CREATE INDEX IF NOT EXISTS idx_data_entity_parent_id
    ON data_entity(parent_id)
    WHERE parent_id IS NOT NULL;

-- bigint_02 = entityDefinitionId FK in meta_field_definition
CREATE INDEX IF NOT EXISTS idx_meta_field_def_entity_def
    ON meta_field_definition(tenant_id, bigint_02)
    WHERE status != 'DELETED';

-- idx_acl_user_role_user already exists from V4 — only add if missing
CREATE INDEX IF NOT EXISTS idx_acl_user_role_user_v29
    ON acl_user_role(user_id);

CREATE INDEX IF NOT EXISTS idx_acl_role_permission_role_v29
    ON acl_role_permission(role_id);

CREATE INDEX IF NOT EXISTS idx_acl_role_permission_perm_v29
    ON acl_role_permission(permission_id);

-- acl_entity_access has no status column
CREATE INDEX IF NOT EXISTS idx_acl_entity_access_entity_record
    ON acl_entity_access(tenant_id, entity_id, record_id);

CREATE INDEX IF NOT EXISTS idx_acl_entity_access_user_v29
    ON acl_entity_access(user_id)
    WHERE user_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_acl_entity_access_role_v29
    ON acl_entity_access(role_id)
    WHERE role_id IS NOT NULL;

-- idx_field_perm_entity_role exists from V7; add covering index with field_id
CREATE INDEX IF NOT EXISTS idx_acl_field_permission_full
    ON acl_field_permission(tenant_id, entity_id, role_id, field_id);

-- platform_event uses event_status column
CREATE INDEX IF NOT EXISTS idx_platform_event_pending
    ON platform_event(tenant_id, event_status, created_at)
    WHERE event_status IN ('PENDING', 'FAILED');

CREATE INDEX IF NOT EXISTS idx_platform_event_published_at
    ON platform_event(published_at DESC)
    WHERE event_status = 'PUBLISHED';

CREATE INDEX IF NOT EXISTS idx_tenant_infra_config_lookup
    ON tenant_infrastructure_config(tenant_id, infrastructure_layer, is_default)
    WHERE is_active = true;

-- text_01 = instanceStatus in data_workflow_instance
CREATE INDEX IF NOT EXISTS idx_workflow_instance_running
    ON data_workflow_instance(tenant_id, text_01)
    WHERE status != 'DELETED' AND text_01 IN ('RUNNING', 'PENDING');

CREATE INDEX IF NOT EXISTS idx_api_key_hash_v29
    ON api_key(key_hash)
    WHERE status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_api_key_tenant_v29
    ON api_key(tenant_id, user_id)
    WHERE status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_audit_log_user
    ON audit_log(tenant_id, user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_log_resource
    ON audit_log(tenant_id, resource_type, resource_id, created_at DESC);

-- ============================================================================
-- SECTION 5: UNIQUE CONSTRAINTS (HIGH)
-- ============================================================================

CREATE UNIQUE INDEX IF NOT EXISTS idx_api_key_prefix_unique
    ON api_key(key_prefix)
    WHERE status = 'ACTIVE';

-- idx_meta_entity_def_name already exists from earlier partial run; skip
-- CREATE UNIQUE INDEX IF NOT EXISTS idx_meta_entity_def_name_unique

-- bigint_02 = entityDefinitionId, text_01 = fieldName
CREATE UNIQUE INDEX IF NOT EXISTS idx_meta_field_def_name_unique
    ON meta_field_definition(tenant_id, bigint_02, text_01)
    WHERE status != 'DELETED';

-- ============================================================================
-- SECTION 6: QUERY PERFORMANCE HELPERS (MEDIUM)
-- ============================================================================

CREATE INDEX IF NOT EXISTS idx_data_entity_created_at
    ON data_entity(tenant_id, entity_id, created_at DESC)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_entity_updated_at
    ON data_entity(tenant_id, entity_id, updated_at DESC)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_data_notification_unread
    ON data_notification(tenant_id, bigint_01, bigint_02, created_at DESC)
    WHERE status != 'DELETED';

CREATE INDEX IF NOT EXISTS idx_meta_dashboard_owner
    ON meta_dashboard(tenant_id, bigint_01)
    WHERE status != 'DELETED';
