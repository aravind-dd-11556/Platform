-- Phase 9G: Multi-Organization & Sites

CREATE TABLE organization (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    parent_org_id   BIGINT REFERENCES organization(id),
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    org_type        VARCHAR(50) DEFAULT 'STANDARD',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_org_name_tenant UNIQUE (tenant_id, name)
);

CREATE TABLE site (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    org_id          BIGINT NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    address         TEXT,
    city            VARCHAR(100),
    country         VARCHAR(100),
    timezone        VARCHAR(50),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_site_name_org UNIQUE (org_id, name)
);

CREATE TABLE user_organization (
    user_id     BIGINT NOT NULL REFERENCES acl_user(id) ON DELETE CASCADE,
    org_id      BIGINT NOT NULL REFERENCES organization(id) ON DELETE CASCADE,
    site_id     BIGINT REFERENCES site(id),
    role_in_org VARCHAR(50) DEFAULT 'MEMBER',
    assigned_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, org_id)
);

CREATE TABLE cross_org_access (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    source_org_id   BIGINT NOT NULL REFERENCES organization(id),
    target_org_id   BIGINT NOT NULL REFERENCES organization(id),
    access_level    VARCHAR(50) NOT NULL DEFAULT 'READ',
    granted_by      BIGINT NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMP,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

ALTER TABLE acl_user ADD COLUMN org_id BIGINT REFERENCES organization(id);
ALTER TABLE acl_user ADD COLUMN site_id BIGINT REFERENCES site(id);
