-- ============================================================================
-- V3: Auxiliary Tables (7 tables)
-- Each with its own specialized schema
-- PRD Section 5.1.3
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. AUX_LARGE_TEXT
-- Stores large text fields (CLOB/TEXT)
-- ---------------------------------------------------------------------------
CREATE TABLE aux_large_text (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    field_name      VARCHAR(255) NOT NULL,
    content         TEXT,
    content_type    VARCHAR(50) DEFAULT 'text/plain',
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT
);

-- ---------------------------------------------------------------------------
-- 2. AUX_INDEX
-- Full-text search indexes
-- ---------------------------------------------------------------------------
CREATE TABLE aux_index (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    index_type      VARCHAR(50) NOT NULL DEFAULT 'fulltext',
    index_data      JSONB,
    search_vector   TSVECTOR,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);

-- ---------------------------------------------------------------------------
-- 3. AUX_LOOKUP
-- Reference data and enumerations
-- ---------------------------------------------------------------------------
CREATE TABLE aux_lookup (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    lookup_type         VARCHAR(255) NOT NULL,
    lookup_key          VARCHAR(255) NOT NULL,
    lookup_value        VARCHAR(1000) NOT NULL,
    display_order       INTEGER DEFAULT 0,
    parent_lookup_id    BIGINT,
    is_active           BOOLEAN DEFAULT TRUE,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_by          BIGINT
);

-- ---------------------------------------------------------------------------
-- 4. AUX_RELATIONSHIP
-- Junction tables for many-to-many relationships
-- ---------------------------------------------------------------------------
CREATE TABLE aux_relationship (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    source_entity_id    BIGINT NOT NULL,
    source_record_id    BIGINT NOT NULL,
    target_entity_id    BIGINT NOT NULL,
    target_record_id    BIGINT NOT NULL,
    relationship_type   VARCHAR(100) NOT NULL,
    metadata            JSONB,
    created_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by          BIGINT,
    updated_by          BIGINT
);

-- ---------------------------------------------------------------------------
-- 5. AUX_FILE
-- File attachments and media
-- ---------------------------------------------------------------------------
CREATE TABLE aux_file (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    field_name      VARCHAR(255),
    file_name       VARCHAR(500) NOT NULL,
    file_path       VARCHAR(1000) NOT NULL,
    file_size       BIGINT,
    mime_type       VARCHAR(255),
    storage_type    VARCHAR(20) DEFAULT 'local',
    checksum        VARCHAR(128),
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by      BIGINT,
    updated_by      BIGINT
);

-- ---------------------------------------------------------------------------
-- 6. AUX_FORMULA_CACHE
-- Cached formula calculation results
-- ---------------------------------------------------------------------------
CREATE TABLE aux_formula_cache (
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT NOT NULL,
    entity_id           BIGINT NOT NULL,
    record_id           BIGINT NOT NULL,
    formula_field_id    BIGINT NOT NULL,
    calculated_text     TEXT,
    calculated_bigint   BIGINT,
    calculated_at       TIMESTAMP NOT NULL DEFAULT NOW(),
    dependencies        JSONB,
    is_stale            BOOLEAN DEFAULT FALSE
);

-- ---------------------------------------------------------------------------
-- 7. AUX_SEARCH_INDEX
-- Full-text search index entries
-- ---------------------------------------------------------------------------
CREATE TABLE aux_search_index (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    search_text     TSVECTOR,
    raw_text        TEXT,
    metadata        JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP NOT NULL DEFAULT NOW()
);
