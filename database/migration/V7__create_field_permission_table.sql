-- =============================================================
-- V7: Field-level permission table for record & field security
-- =============================================================

CREATE TABLE acl_field_permission (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_id   BIGINT NOT NULL,
    field_id    BIGINT NOT NULL,
    role_id     BIGINT NOT NULL,
    can_read    BOOLEAN NOT NULL DEFAULT TRUE,
    can_edit    BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    CONSTRAINT uq_field_perm UNIQUE (tenant_id, entity_id, field_id, role_id),
    CONSTRAINT fk_fp_role FOREIGN KEY (role_id) REFERENCES acl_role(id) ON DELETE CASCADE
);

CREATE INDEX idx_field_perm_entity_role ON acl_field_permission(tenant_id, entity_id, role_id);
