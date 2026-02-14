-- ============================================================================
-- V2: Data Tables (8 tables)
-- Template: 100 TEXT + 100 BIGINT columns + standard audit columns
-- PRD Section 5.1.2
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. DATA_ENTITY
-- Main entity data storage (all entity instances)
-- ---------------------------------------------------------------------------
CREATE TABLE data_entity (
    id          BIGSERIAL PRIMARY KEY,
    tenant_id   BIGINT NOT NULL,
    entity_id   BIGINT NOT NULL,
    parent_id   BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    text_11 VARCHAR(1000), text_12 VARCHAR(1000), text_13 VARCHAR(1000), text_14 VARCHAR(1000), text_15 VARCHAR(1000),
    text_16 VARCHAR(1000), text_17 VARCHAR(1000), text_18 VARCHAR(1000), text_19 VARCHAR(1000), text_20 VARCHAR(1000),
    text_21 VARCHAR(1000), text_22 VARCHAR(1000), text_23 VARCHAR(1000), text_24 VARCHAR(1000), text_25 VARCHAR(1000),
    text_26 VARCHAR(1000), text_27 VARCHAR(1000), text_28 VARCHAR(1000), text_29 VARCHAR(1000), text_30 VARCHAR(1000),
    text_31 VARCHAR(1000), text_32 VARCHAR(1000), text_33 VARCHAR(1000), text_34 VARCHAR(1000), text_35 VARCHAR(1000),
    text_36 VARCHAR(1000), text_37 VARCHAR(1000), text_38 VARCHAR(1000), text_39 VARCHAR(1000), text_40 VARCHAR(1000),
    text_41 VARCHAR(1000), text_42 VARCHAR(1000), text_43 VARCHAR(1000), text_44 VARCHAR(1000), text_45 VARCHAR(1000),
    text_46 VARCHAR(1000), text_47 VARCHAR(1000), text_48 VARCHAR(1000), text_49 VARCHAR(1000), text_50 VARCHAR(1000),
    text_51 VARCHAR(1000), text_52 VARCHAR(1000), text_53 VARCHAR(1000), text_54 VARCHAR(1000), text_55 VARCHAR(1000),
    text_56 VARCHAR(1000), text_57 VARCHAR(1000), text_58 VARCHAR(1000), text_59 VARCHAR(1000), text_60 VARCHAR(1000),
    text_61 VARCHAR(1000), text_62 VARCHAR(1000), text_63 VARCHAR(1000), text_64 VARCHAR(1000), text_65 VARCHAR(1000),
    text_66 VARCHAR(1000), text_67 VARCHAR(1000), text_68 VARCHAR(1000), text_69 VARCHAR(1000), text_70 VARCHAR(1000),
    text_71 VARCHAR(1000), text_72 VARCHAR(1000), text_73 VARCHAR(1000), text_74 VARCHAR(1000), text_75 VARCHAR(1000),
    text_76 VARCHAR(1000), text_77 VARCHAR(1000), text_78 VARCHAR(1000), text_79 VARCHAR(1000), text_80 VARCHAR(1000),
    text_81 VARCHAR(1000), text_82 VARCHAR(1000), text_83 VARCHAR(1000), text_84 VARCHAR(1000), text_85 VARCHAR(1000),
    text_86 VARCHAR(1000), text_87 VARCHAR(1000), text_88 VARCHAR(1000), text_89 VARCHAR(1000), text_90 VARCHAR(1000),
    text_91 VARCHAR(1000), text_92 VARCHAR(1000), text_93 VARCHAR(1000), text_94 VARCHAR(1000), text_95 VARCHAR(1000),
    text_96 VARCHAR(1000), text_97 VARCHAR(1000), text_98 VARCHAR(1000), text_99 VARCHAR(1000), text_100 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    bigint_26 BIGINT, bigint_27 BIGINT, bigint_28 BIGINT, bigint_29 BIGINT, bigint_30 BIGINT,
    bigint_31 BIGINT, bigint_32 BIGINT, bigint_33 BIGINT, bigint_34 BIGINT, bigint_35 BIGINT,
    bigint_36 BIGINT, bigint_37 BIGINT, bigint_38 BIGINT, bigint_39 BIGINT, bigint_40 BIGINT,
    bigint_41 BIGINT, bigint_42 BIGINT, bigint_43 BIGINT, bigint_44 BIGINT, bigint_45 BIGINT,
    bigint_46 BIGINT, bigint_47 BIGINT, bigint_48 BIGINT, bigint_49 BIGINT, bigint_50 BIGINT,
    bigint_51 BIGINT, bigint_52 BIGINT, bigint_53 BIGINT, bigint_54 BIGINT, bigint_55 BIGINT,
    bigint_56 BIGINT, bigint_57 BIGINT, bigint_58 BIGINT, bigint_59 BIGINT, bigint_60 BIGINT,
    bigint_61 BIGINT, bigint_62 BIGINT, bigint_63 BIGINT, bigint_64 BIGINT, bigint_65 BIGINT,
    bigint_66 BIGINT, bigint_67 BIGINT, bigint_68 BIGINT, bigint_69 BIGINT, bigint_70 BIGINT,
    bigint_71 BIGINT, bigint_72 BIGINT, bigint_73 BIGINT, bigint_74 BIGINT, bigint_75 BIGINT,
    bigint_76 BIGINT, bigint_77 BIGINT, bigint_78 BIGINT, bigint_79 BIGINT, bigint_80 BIGINT,
    bigint_81 BIGINT, bigint_82 BIGINT, bigint_83 BIGINT, bigint_84 BIGINT, bigint_85 BIGINT,
    bigint_86 BIGINT, bigint_87 BIGINT, bigint_88 BIGINT, bigint_89 BIGINT, bigint_90 BIGINT,
    bigint_91 BIGINT, bigint_92 BIGINT, bigint_93 BIGINT, bigint_94 BIGINT, bigint_95 BIGINT,
    bigint_96 BIGINT, bigint_97 BIGINT, bigint_98 BIGINT, bigint_99 BIGINT, bigint_100 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 2. DATA_ENTITY_HISTORY
-- Historical versions of entities (versioning)
-- Same structure as DATA_ENTITY + original_id reference
-- ---------------------------------------------------------------------------
CREATE TABLE data_entity_history (
    id              BIGSERIAL PRIMARY KEY,
    original_id     BIGINT NOT NULL,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    text_11 VARCHAR(1000), text_12 VARCHAR(1000), text_13 VARCHAR(1000), text_14 VARCHAR(1000), text_15 VARCHAR(1000),
    text_16 VARCHAR(1000), text_17 VARCHAR(1000), text_18 VARCHAR(1000), text_19 VARCHAR(1000), text_20 VARCHAR(1000),
    text_21 VARCHAR(1000), text_22 VARCHAR(1000), text_23 VARCHAR(1000), text_24 VARCHAR(1000), text_25 VARCHAR(1000),
    text_26 VARCHAR(1000), text_27 VARCHAR(1000), text_28 VARCHAR(1000), text_29 VARCHAR(1000), text_30 VARCHAR(1000),
    text_31 VARCHAR(1000), text_32 VARCHAR(1000), text_33 VARCHAR(1000), text_34 VARCHAR(1000), text_35 VARCHAR(1000),
    text_36 VARCHAR(1000), text_37 VARCHAR(1000), text_38 VARCHAR(1000), text_39 VARCHAR(1000), text_40 VARCHAR(1000),
    text_41 VARCHAR(1000), text_42 VARCHAR(1000), text_43 VARCHAR(1000), text_44 VARCHAR(1000), text_45 VARCHAR(1000),
    text_46 VARCHAR(1000), text_47 VARCHAR(1000), text_48 VARCHAR(1000), text_49 VARCHAR(1000), text_50 VARCHAR(1000),
    text_51 VARCHAR(1000), text_52 VARCHAR(1000), text_53 VARCHAR(1000), text_54 VARCHAR(1000), text_55 VARCHAR(1000),
    text_56 VARCHAR(1000), text_57 VARCHAR(1000), text_58 VARCHAR(1000), text_59 VARCHAR(1000), text_60 VARCHAR(1000),
    text_61 VARCHAR(1000), text_62 VARCHAR(1000), text_63 VARCHAR(1000), text_64 VARCHAR(1000), text_65 VARCHAR(1000),
    text_66 VARCHAR(1000), text_67 VARCHAR(1000), text_68 VARCHAR(1000), text_69 VARCHAR(1000), text_70 VARCHAR(1000),
    text_71 VARCHAR(1000), text_72 VARCHAR(1000), text_73 VARCHAR(1000), text_74 VARCHAR(1000), text_75 VARCHAR(1000),
    text_76 VARCHAR(1000), text_77 VARCHAR(1000), text_78 VARCHAR(1000), text_79 VARCHAR(1000), text_80 VARCHAR(1000),
    text_81 VARCHAR(1000), text_82 VARCHAR(1000), text_83 VARCHAR(1000), text_84 VARCHAR(1000), text_85 VARCHAR(1000),
    text_86 VARCHAR(1000), text_87 VARCHAR(1000), text_88 VARCHAR(1000), text_89 VARCHAR(1000), text_90 VARCHAR(1000),
    text_91 VARCHAR(1000), text_92 VARCHAR(1000), text_93 VARCHAR(1000), text_94 VARCHAR(1000), text_95 VARCHAR(1000),
    text_96 VARCHAR(1000), text_97 VARCHAR(1000), text_98 VARCHAR(1000), text_99 VARCHAR(1000), text_100 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    bigint_21 BIGINT, bigint_22 BIGINT, bigint_23 BIGINT, bigint_24 BIGINT, bigint_25 BIGINT,
    bigint_26 BIGINT, bigint_27 BIGINT, bigint_28 BIGINT, bigint_29 BIGINT, bigint_30 BIGINT,
    bigint_31 BIGINT, bigint_32 BIGINT, bigint_33 BIGINT, bigint_34 BIGINT, bigint_35 BIGINT,
    bigint_36 BIGINT, bigint_37 BIGINT, bigint_38 BIGINT, bigint_39 BIGINT, bigint_40 BIGINT,
    bigint_41 BIGINT, bigint_42 BIGINT, bigint_43 BIGINT, bigint_44 BIGINT, bigint_45 BIGINT,
    bigint_46 BIGINT, bigint_47 BIGINT, bigint_48 BIGINT, bigint_49 BIGINT, bigint_50 BIGINT,
    bigint_51 BIGINT, bigint_52 BIGINT, bigint_53 BIGINT, bigint_54 BIGINT, bigint_55 BIGINT,
    bigint_56 BIGINT, bigint_57 BIGINT, bigint_58 BIGINT, bigint_59 BIGINT, bigint_60 BIGINT,
    bigint_61 BIGINT, bigint_62 BIGINT, bigint_63 BIGINT, bigint_64 BIGINT, bigint_65 BIGINT,
    bigint_66 BIGINT, bigint_67 BIGINT, bigint_68 BIGINT, bigint_69 BIGINT, bigint_70 BIGINT,
    bigint_71 BIGINT, bigint_72 BIGINT, bigint_73 BIGINT, bigint_74 BIGINT, bigint_75 BIGINT,
    bigint_76 BIGINT, bigint_77 BIGINT, bigint_78 BIGINT, bigint_79 BIGINT, bigint_80 BIGINT,
    bigint_81 BIGINT, bigint_82 BIGINT, bigint_83 BIGINT, bigint_84 BIGINT, bigint_85 BIGINT,
    bigint_86 BIGINT, bigint_87 BIGINT, bigint_88 BIGINT, bigint_89 BIGINT, bigint_90 BIGINT,
    bigint_91 BIGINT, bigint_92 BIGINT, bigint_93 BIGINT, bigint_94 BIGINT, bigint_95 BIGINT,
    bigint_96 BIGINT, bigint_97 BIGINT, bigint_98 BIGINT, bigint_99 BIGINT, bigint_100 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 3. DATA_ENTITY_AUDIT
-- Audit trail for all changes
-- ---------------------------------------------------------------------------
CREATE TABLE data_entity_audit (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    record_id       BIGINT NOT NULL,
    action          VARCHAR(20) NOT NULL,
    field_name      VARCHAR(255),
    old_value       TEXT,
    new_value       TEXT,
    changed_at      TIMESTAMP NOT NULL DEFAULT NOW(),
    changed_by      BIGINT,
    metadata        JSONB
);

-- ---------------------------------------------------------------------------
-- 4. DATA_WORKFLOW_INSTANCE
-- Active workflow execution instances
-- ---------------------------------------------------------------------------
CREATE TABLE data_workflow_instance (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    text_11 VARCHAR(1000), text_12 VARCHAR(1000), text_13 VARCHAR(1000), text_14 VARCHAR(1000), text_15 VARCHAR(1000),
    text_16 VARCHAR(1000), text_17 VARCHAR(1000), text_18 VARCHAR(1000), text_19 VARCHAR(1000), text_20 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 5. DATA_WORKFLOW_HISTORY
-- Completed workflow execution history
-- ---------------------------------------------------------------------------
CREATE TABLE data_workflow_history (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    text_11 VARCHAR(1000), text_12 VARCHAR(1000), text_13 VARCHAR(1000), text_14 VARCHAR(1000), text_15 VARCHAR(1000),
    text_16 VARCHAR(1000), text_17 VARCHAR(1000), text_18 VARCHAR(1000), text_19 VARCHAR(1000), text_20 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    bigint_11 BIGINT, bigint_12 BIGINT, bigint_13 BIGINT, bigint_14 BIGINT, bigint_15 BIGINT,
    bigint_16 BIGINT, bigint_17 BIGINT, bigint_18 BIGINT, bigint_19 BIGINT, bigint_20 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 6. DATA_APPROVAL
-- Approval requests and status
-- ---------------------------------------------------------------------------
CREATE TABLE data_approval (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 7. DATA_TASK
-- Task management data
-- ---------------------------------------------------------------------------
CREATE TABLE data_task (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);

-- ---------------------------------------------------------------------------
-- 8. DATA_NOTIFICATION
-- Notification records
-- ---------------------------------------------------------------------------
CREATE TABLE data_notification (
    id              BIGSERIAL PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    entity_id       BIGINT NOT NULL,
    parent_id       BIGINT,
    text_01 VARCHAR(1000), text_02 VARCHAR(1000), text_03 VARCHAR(1000), text_04 VARCHAR(1000), text_05 VARCHAR(1000),
    text_06 VARCHAR(1000), text_07 VARCHAR(1000), text_08 VARCHAR(1000), text_09 VARCHAR(1000), text_10 VARCHAR(1000),
    bigint_01 BIGINT, bigint_02 BIGINT, bigint_03 BIGINT, bigint_04 BIGINT, bigint_05 BIGINT,
    bigint_06 BIGINT, bigint_07 BIGINT, bigint_08 BIGINT, bigint_09 BIGINT, bigint_10 BIGINT,
    created_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP NOT NULL DEFAULT NOW(),
    created_by  BIGINT,
    updated_by  BIGINT,
    version     INTEGER NOT NULL DEFAULT 1,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
);
