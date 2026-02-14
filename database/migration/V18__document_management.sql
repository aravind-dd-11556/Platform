-- ============================================================================
-- V18: Document Management & E-Signatures
-- PRD Section 15.7
-- ============================================================================

-- 1. Enhance aux_file for document management
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS version_number INTEGER NOT NULL DEFAULT 1;
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS parent_file_id BIGINT;
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS is_latest BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS folder_path VARCHAR(1000);
ALTER TABLE aux_file ADD COLUMN IF NOT EXISTS tags VARCHAR(1000);

ALTER TABLE aux_file ADD CONSTRAINT fk_aux_file_parent
    FOREIGN KEY (parent_file_id) REFERENCES aux_file(id);

CREATE INDEX IF NOT EXISTS idx_aux_file_tenant_status ON aux_file(tenant_id, status);
CREATE INDEX IF NOT EXISTS idx_aux_file_parent ON aux_file(parent_file_id);
CREATE INDEX IF NOT EXISTS idx_aux_file_folder ON aux_file(tenant_id, folder_path) WHERE status <> 'DELETED';
CREATE INDEX IF NOT EXISTS idx_aux_file_latest ON aux_file(tenant_id, entity_id, record_id, is_latest)
    WHERE is_latest = TRUE AND status <> 'DELETED';

-- 2. Document Template
CREATE TABLE document_template (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    entity_id       BIGINT,
    content         TEXT NOT NULL,
    placeholders    TEXT,
    format          VARCHAR(20) NOT NULL DEFAULT 'HTML',
    category        VARCHAR(100),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT,
    version         INTEGER NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- 3. Document Signature Request (envelope)
CREATE TABLE document_signature_request (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    document_id     BIGINT NOT NULL REFERENCES aux_file(id),
    requester_id    BIGINT NOT NULL,
    title           VARCHAR(500),
    message         TEXT,
    signing_type    VARCHAR(20) NOT NULL DEFAULT 'PARALLEL',
    request_status  VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    expires_at      TIMESTAMP,
    completed_at    TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    version         INTEGER NOT NULL DEFAULT 1,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- 4. Document Signature (individual signer)
CREATE TABLE document_signature (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,
    signature_request_id    BIGINT NOT NULL REFERENCES document_signature_request(id),
    signer_user_id          BIGINT NOT NULL,
    signer_email            VARCHAR(255),
    sign_order              INTEGER NOT NULL DEFAULT 1,
    signer_status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    signed_at               TIMESTAMP,
    declined_at             TIMESTAMP,
    decline_reason          TEXT,
    signature_data          TEXT,
    signature_type          VARCHAR(20),
    ip_address              VARCHAR(50),
    user_agent              VARCHAR(500),
    reminder_sent_at        TIMESTAMP,
    reminder_count          INTEGER NOT NULL DEFAULT 0,
    created_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMP NOT NULL DEFAULT NOW(),
    version                 INTEGER NOT NULL DEFAULT 1,
    status                  VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- 5. Document Activity Log (audit trail)
CREATE TABLE document_activity_log (
    id                      BIGSERIAL PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,
    document_id             BIGINT NOT NULL REFERENCES aux_file(id),
    signature_request_id    BIGINT,
    user_id                 BIGINT,
    activity_type           VARCHAR(50) NOT NULL,
    details                 TEXT,
    ip_address              VARCHAR(50),
    user_agent              VARCHAR(500),
    created_at              TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Indexes
CREATE INDEX idx_doc_template_tenant ON document_template(tenant_id, status);
CREATE UNIQUE INDEX idx_doc_template_name ON document_template(tenant_id, name) WHERE status <> 'DELETED';
CREATE INDEX idx_sig_req_tenant ON document_signature_request(tenant_id, status);
CREATE INDEX idx_sig_req_document ON document_signature_request(document_id);
CREATE INDEX idx_doc_sig_request ON document_signature(signature_request_id);
CREATE INDEX idx_doc_sig_pending ON document_signature(tenant_id, signer_user_id, signer_status)
    WHERE signer_status = 'PENDING' AND status <> 'DELETED';
CREATE INDEX idx_doc_activity_doc ON document_activity_log(document_id);
CREATE INDEX idx_doc_activity_tenant ON document_activity_log(tenant_id, created_at DESC);
