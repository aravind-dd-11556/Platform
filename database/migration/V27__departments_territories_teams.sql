-- V27: Departments, Territories, and Teams
-- Phase 8 deferred: department-based access, territory management, team/group sharing

-- ============================================================
-- Department Hierarchy (self-referential)
-- ============================================================
CREATE TABLE IF NOT EXISTS acl_department (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    name                VARCHAR(200) NOT NULL,
    description         TEXT,
    parent_department_id BIGINT,
    manager_user_id     BIGINT,
    department_code     VARCHAR(50),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_by          BIGINT,
    CONSTRAINT fk_dept_parent FOREIGN KEY (parent_department_id) REFERENCES acl_department(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_dept_tenant ON acl_department(tenant_id);
CREATE INDEX IF NOT EXISTS idx_dept_parent ON acl_department(parent_department_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_dept_code_tenant ON acl_department(tenant_id, department_code) WHERE department_code IS NOT NULL;

-- User → Department membership
CREATE TABLE IF NOT EXISTS acl_user_department (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    department_id   BIGINT NOT NULL,
    role_in_dept    VARCHAR(50) DEFAULT 'MEMBER',  -- MEMBER, MANAGER, HEAD
    is_primary      BOOLEAN NOT NULL DEFAULT FALSE,
    assigned_at     TIMESTAMP NOT NULL DEFAULT NOW(),
    assigned_by     BIGINT,
    CONSTRAINT fk_ud_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_ud_dept FOREIGN KEY (department_id) REFERENCES acl_department(id) ON DELETE CASCADE,
    CONSTRAINT uq_user_dept UNIQUE (tenant_id, user_id, department_id)
);

CREATE INDEX IF NOT EXISTS idx_ud_dept ON acl_user_department(department_id);
CREATE INDEX IF NOT EXISTS idx_ud_user ON acl_user_department(user_id);

-- ============================================================
-- Territory Management (geographic / sales regions)
-- ============================================================
CREATE TABLE IF NOT EXISTS crm_territory (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    name                VARCHAR(200) NOT NULL,
    description         TEXT,
    parent_territory_id BIGINT,
    territory_type      VARCHAR(30) NOT NULL DEFAULT 'REGION',  -- GLOBAL, REGION, COUNTRY, STATE, CITY, CUSTOM
    territory_code      VARCHAR(50),
    metadata            JSONB,      -- store geo data, color, etc.
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_by          BIGINT,
    CONSTRAINT fk_terr_parent FOREIGN KEY (parent_territory_id) REFERENCES crm_territory(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_terr_tenant ON crm_territory(tenant_id);
CREATE INDEX IF NOT EXISTS idx_terr_parent ON crm_territory(parent_territory_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_terr_code_tenant ON crm_territory(tenant_id, territory_code) WHERE territory_code IS NOT NULL;

-- User → Territory assignment (who owns/manages which territory)
CREATE TABLE IF NOT EXISTS crm_territory_user (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    territory_id    BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    role_in_terr    VARCHAR(30) DEFAULT 'ASSIGNED',  -- OWNER, ASSIGNED, BACKUP
    assigned_at     TIMESTAMP NOT NULL DEFAULT NOW(),
    assigned_by     BIGINT,
    CONSTRAINT fk_tu_territory FOREIGN KEY (territory_id) REFERENCES crm_territory(id) ON DELETE CASCADE,
    CONSTRAINT fk_tu_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_territory_user UNIQUE (tenant_id, territory_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_tu_territory ON crm_territory_user(territory_id);
CREATE INDEX IF NOT EXISTS idx_tu_user ON crm_territory_user(user_id);

-- ============================================================
-- Teams (cross-functional groups for collaboration)
-- ============================================================
CREATE TABLE IF NOT EXISTS acl_team (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    team_type   VARCHAR(30) DEFAULT 'STANDARD',  -- STANDARD, PROJECT, SUPPORT, SALES
    owner_user_id BIGINT,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT
);

CREATE INDEX IF NOT EXISTS idx_team_tenant ON acl_team(tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_team_name_tenant ON acl_team(tenant_id, name);

-- User → Team membership
CREATE TABLE IF NOT EXISTS acl_team_member (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    team_id         BIGINT NOT NULL,
    user_id         BIGINT NOT NULL,
    role_in_team    VARCHAR(30) DEFAULT 'MEMBER',  -- MEMBER, LEAD, MANAGER
    joined_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    added_by        BIGINT,
    CONSTRAINT fk_tm_team FOREIGN KEY (team_id) REFERENCES acl_team(id) ON DELETE CASCADE,
    CONSTRAINT fk_tm_user FOREIGN KEY (user_id) REFERENCES acl_user(id) ON DELETE CASCADE,
    CONSTRAINT uq_team_member UNIQUE (tenant_id, team_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_tm_team ON acl_team_member(team_id);
CREATE INDEX IF NOT EXISTS idx_tm_user ON acl_team_member(user_id);

-- ============================================================
-- Extend acl_entity_access for team + department sharing
-- ============================================================
ALTER TABLE acl_entity_access ADD COLUMN IF NOT EXISTS team_id BIGINT;
ALTER TABLE acl_entity_access ADD COLUMN IF NOT EXISTS department_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_aea_team ON acl_entity_access(team_id) WHERE team_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_aea_dept ON acl_entity_access(department_id) WHERE department_id IS NOT NULL;
