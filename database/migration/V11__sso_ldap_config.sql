-- Phase 9E: SSO (SAML 2.0) & LDAP Configuration

CREATE TABLE saml_config (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL UNIQUE,
    enabled                 BOOLEAN NOT NULL DEFAULT FALSE,
    entity_id               VARCHAR(500) NOT NULL,
    idp_entity_id           VARCHAR(500),
    idp_sso_url             VARCHAR(1000),
    idp_certificate         TEXT,
    sp_private_key          TEXT,
    sp_certificate          TEXT,
    name_id_format          VARCHAR(255) DEFAULT 'urn:oasis:names:tc:SAML:1.1:nameid-format:emailAddress',
    attribute_mapping       JSONB,
    auto_provision_users    BOOLEAN NOT NULL DEFAULT TRUE,
    default_role_id         BIGINT,
    created_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by              BIGINT
);

CREATE TABLE ldap_config (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL UNIQUE,
    enabled             BOOLEAN NOT NULL DEFAULT FALSE,
    server_url          VARCHAR(1000) NOT NULL,
    base_dn             VARCHAR(500) NOT NULL,
    bind_dn             VARCHAR(500),
    bind_password       VARCHAR(500),
    user_search_base    VARCHAR(500) DEFAULT 'ou=users',
    user_search_filter  VARCHAR(500) DEFAULT '(uid={0})',
    email_attribute     VARCHAR(100) DEFAULT 'mail',
    first_name_attr     VARCHAR(100) DEFAULT 'givenName',
    last_name_attr      VARCHAR(100) DEFAULT 'sn',
    group_search_base   VARCHAR(500),
    group_search_filter VARCHAR(500),
    auto_provision      BOOLEAN NOT NULL DEFAULT TRUE,
    default_role_id     BIGINT,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by          BIGINT
);
