-- ============================================================================
-- V4: Access Control Tables (6 tables)
-- PRD Section 5.1.4
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. ACL_USER
-- User accounts
-- ---------------------------------------------------------------------------
CREATE TABLE acl_user (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    username        VARCHAR(255) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(500) NOT NULL,
    first_name      VARCHAR(255),
    last_name       VARCHAR(255),
    phone           VARCHAR(50),
    avatar_url      VARCHAR(1000),
    locale          VARCHAR(10) DEFAULT 'en',
    timezone        VARCHAR(50) DEFAULT 'UTC',
    last_login_at   TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    version         INTEGER NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_acl_user_username_tenant UNIQUE (username, tenant_id),
    CONSTRAINT uq_acl_user_email_tenant UNIQUE (email, tenant_id)
);

-- ---------------------------------------------------------------------------
-- 2. ACL_ROLE
-- Role definitions
-- ---------------------------------------------------------------------------
CREATE TABLE acl_role (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    role_name       VARCHAR(255) NOT NULL,
    description     TEXT,
    is_system_role  BOOLEAN DEFAULT FALSE,
    parent_role_id  BIGINT,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    version         INTEGER NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    CONSTRAINT uq_acl_role_name_tenant UNIQUE (role_name, tenant_id)
);

-- ---------------------------------------------------------------------------
-- 3. ACL_PERMISSION
-- Permission definitions
-- ---------------------------------------------------------------------------
CREATE TABLE acl_permission (
    id                  BIGSERIAL PRIMARY KEY,
    permission_name     VARCHAR(255) NOT NULL,
    resource_type       VARCHAR(100) NOT NULL,
    action              VARCHAR(50) NOT NULL,
    description         TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_acl_permission UNIQUE (permission_name, resource_type, action)
);

-- ---------------------------------------------------------------------------
-- 4. ACL_USER_ROLE
-- User-Role assignments
-- ---------------------------------------------------------------------------
CREATE TABLE acl_user_role (
    user_id     BIGINT NOT NULL,
    role_id     BIGINT NOT NULL,
    tenant_id   BIGINT NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT NOW(),
    assigned_by BIGINT,
    PRIMARY KEY (user_id, role_id, tenant_id),
    CONSTRAINT fk_acl_ur_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_acl_ur_role FOREIGN KEY (role_id) REFERENCES acl_role(id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- 5. ACL_ROLE_PERMISSION
-- Role-Permission assignments
-- ---------------------------------------------------------------------------
CREATE TABLE acl_role_permission (
    role_id         BIGINT NOT NULL,
    permission_id   BIGINT NOT NULL,
    assigned_at     TIMESTAMP NOT NULL DEFAULT NOW(),
    assigned_by     BIGINT,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_acl_rp_role FOREIGN KEY (role_id) REFERENCES acl_role(id) ON DELETE CASCADE,
    CONSTRAINT fk_acl_rp_permission FOREIGN KEY (permission_id) REFERENCES acl_permission(id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------------------
-- 6. ACL_ENTITY_ACCESS
-- Entity-level access control
-- ---------------------------------------------------------------------------
CREATE TABLE acl_entity_access (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT,
    user_id         BIGINT,
    role_id         BIGINT,
    permission_id   BIGINT NOT NULL,
    access_type     VARCHAR(10) NOT NULL DEFAULT 'ALLOW',
    conditions      JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    CONSTRAINT fk_acl_ea_permission FOREIGN KEY (permission_id) REFERENCES acl_permission(id)
);
