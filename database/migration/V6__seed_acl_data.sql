-- ============================================================================
-- V6: Seed Default ACL Data (roles, permissions, admin user)
-- Phase 4: Auth & RBAC
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. Default Permissions
-- ---------------------------------------------------------------------------
INSERT INTO acl_permission (permission_name, resource_type, action, description) VALUES
    ('entity:create', 'ENTITY', 'CREATE', 'Create entity definitions'),
    ('entity:read',   'ENTITY', 'READ',   'Read entity definitions'),
    ('entity:update', 'ENTITY', 'UPDATE', 'Update entity definitions'),
    ('entity:delete', 'ENTITY', 'DELETE', 'Delete entity definitions'),
    ('record:create', 'RECORD', 'CREATE', 'Create records'),
    ('record:read',   'RECORD', 'READ',   'Read records'),
    ('record:update', 'RECORD', 'UPDATE', 'Update records'),
    ('record:delete', 'RECORD', 'DELETE', 'Delete records'),
    ('user:manage',   'USER',   'MANAGE', 'Manage user accounts'),
    ('role:manage',   'ROLE',   'MANAGE', 'Manage roles and permissions');

-- ---------------------------------------------------------------------------
-- 2. Default Roles (tenant_id = 1)
-- ---------------------------------------------------------------------------
INSERT INTO acl_role (tenant_id, role_name, description, is_system_role) VALUES
    (1, 'ADMIN', 'System administrator with full access', TRUE),
    (1, 'USER',  'Standard user with basic access', TRUE);

-- ---------------------------------------------------------------------------
-- 3. Assign Permissions to ADMIN Role (all permissions)
-- ---------------------------------------------------------------------------
INSERT INTO acl_role_permission (role_id, permission_id)
    SELECT r.id, p.id
    FROM acl_role r
    CROSS JOIN acl_permission p
    WHERE r.role_name = 'ADMIN' AND r.tenant_id = 1;

-- ---------------------------------------------------------------------------
-- 4. Assign Permissions to USER Role (read entities + record CRUD)
-- ---------------------------------------------------------------------------
INSERT INTO acl_role_permission (role_id, permission_id)
    SELECT r.id, p.id
    FROM acl_role r
    CROSS JOIN acl_permission p
    WHERE r.role_name = 'USER' AND r.tenant_id = 1
      AND p.permission_name IN (
          'entity:read',
          'record:create', 'record:read', 'record:update', 'record:delete'
      );

-- ---------------------------------------------------------------------------
-- 5. Default Admin User (password: admin123)
-- BCrypt hash generated via: BCryptPasswordEncoder().encode("admin123")
-- ---------------------------------------------------------------------------
INSERT INTO acl_user (tenant_id, username, email, password_hash, first_name, last_name)
VALUES (1, 'admin', 'admin@platform.local',
        '$2b$10$Qquxb0/S44uvLqLnQ45ljucWWWqNU2Fuq0LY08pc/wfyubcWYJ4Kq',
        'Platform', 'Admin');

-- ---------------------------------------------------------------------------
-- 6. Assign ADMIN Role to Admin User
-- ---------------------------------------------------------------------------
INSERT INTO acl_user_role (user_id, role_id, tenant_id)
    SELECT u.id, r.id, 1
    FROM acl_user u, acl_role r
    WHERE u.username = 'admin' AND u.tenant_id = 1
      AND r.role_name = 'ADMIN' AND r.tenant_id = 1;
