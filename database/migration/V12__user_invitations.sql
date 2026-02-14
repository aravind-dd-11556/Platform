-- Phase 9F: User Invitations & Provisioning

CREATE TABLE user_invitation (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    email           VARCHAR(255) NOT NULL,
    invite_token    VARCHAR(500) NOT NULL UNIQUE,
    role_id         BIGINT REFERENCES acl_role(id),
    invited_by      BIGINT NOT NULL REFERENCES acl_user(id),
    expires_at      TIMESTAMP NOT NULL,
    accepted_at     TIMESTAMP,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_invitation_token ON user_invitation(invite_token);
CREATE INDEX idx_invitation_tenant ON user_invitation(tenant_id, status);
