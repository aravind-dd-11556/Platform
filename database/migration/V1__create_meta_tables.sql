-- ============================================================================
-- V1: Meta Tables (12 tables)
-- Template: 25 TEXT + 25 BIGINT columns + standard audit columns
-- PRD Section 5.1.1
-- ============================================================================

-- Helper function to create meta tables with the standard template
-- Each meta table follows: ID, TENANT_ID, ENTITY_TYPE, TEXT_01..25, BIGINT_01..25, audit cols

-- ---------------------------------------------------------------------------
-- 1. META_ENTITY_DEFINITION
-- Stores entity schemas and definitions
-- ---------------------------------------------------------------------------
CREATE TABLE meta_entity_definition (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 2. META_FIELD_DEFINITION
-- Field definitions with types, validation, permissions
-- ---------------------------------------------------------------------------
CREATE TABLE meta_field_definition (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 3. META_RELATIONSHIP
-- Entity relationships (one-to-one, one-to-many, many-to-many)
-- ---------------------------------------------------------------------------
CREATE TABLE meta_relationship (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 4. META_VALIDATION_RULE
-- Validation rules for fields
-- ---------------------------------------------------------------------------
CREATE TABLE meta_validation_rule (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 5. META_WORKFLOW
-- Workflow definitions (blueprints, state flows)
-- ---------------------------------------------------------------------------
CREATE TABLE meta_workflow (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 6. META_WORKFLOW_RULE
-- Workflow rules and automation triggers
-- ---------------------------------------------------------------------------
CREATE TABLE meta_workflow_rule (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 7. META_UI_CONFIG
-- UI configuration and layouts (page layouts, form layouts)
-- ---------------------------------------------------------------------------
CREATE TABLE meta_ui_config (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 8. META_DASHBOARD
-- Dashboard definitions and widget configurations
-- ---------------------------------------------------------------------------
CREATE TABLE meta_dashboard (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 9. META_REPORT
-- Report definitions and templates
-- ---------------------------------------------------------------------------
CREATE TABLE meta_report (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 10. META_FORM
-- Form definitions and field configurations
-- ---------------------------------------------------------------------------
CREATE TABLE meta_form (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 11. META_DOCUMENT_TEMPLATE
-- Document templates with placeholders
-- ---------------------------------------------------------------------------
CREATE TABLE meta_document_template (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 12. META_AI_MODEL
-- AI model configurations and metadata
-- ---------------------------------------------------------------------------
CREATE TABLE meta_ai_model (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    text_01 VARCHAR(500), text_02 VARCHAR(500), text_03 VARCHAR(500), text_04 VARCHAR(500), text_05 VARCHAR(500),
    text_06 VARCHAR(500), text_07 VARCHAR(500), text_08 VARCHAR(500), text_09 VARCHAR(500), text_10 VARCHAR(500),
    text_11 VARCHAR(500), text_12 VARCHAR(500), text_13 VARCHAR(500), text_14 VARCHAR(500), text_15 VARCHAR(500),
    text_16 VARCHAR(500), text_17 VARCHAR(500), text_18 VARCHAR(500), text_19 VARCHAR(500), text_20 VARCHAR(500),
    text_21 VARCHAR(500), text_22 VARCHAR(500), text_23 VARCHAR(500), text_24 VARCHAR(500), text_25 VARCHAR(500),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);
