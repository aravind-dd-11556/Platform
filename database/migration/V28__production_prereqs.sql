-- ============================================================================
-- V28: Production Prerequisites (runs inside a transaction — safe DDL only)
-- Must run BEFORE V29 which creates the trigram index on search_index.
-- ============================================================================

-- Enable pg_trgm extension for trigram similarity search (Phase 7 + V29)
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ============================================================================
-- COLUMN TYPE WIDENING: text_11-25 in data_entity → TEXT
-- VARCHAR(1000) is too small for product descriptions, review text,
-- notes, HTML content, and JSON configs stored in these columns.
-- text_01-10 remain VARCHAR(1000) — they store short names/titles/codes.
-- ============================================================================
ALTER TABLE data_entity
    ALTER COLUMN text_11 TYPE TEXT,
    ALTER COLUMN text_12 TYPE TEXT,
    ALTER COLUMN text_13 TYPE TEXT,
    ALTER COLUMN text_14 TYPE TEXT,
    ALTER COLUMN text_15 TYPE TEXT,
    ALTER COLUMN text_16 TYPE TEXT,
    ALTER COLUMN text_17 TYPE TEXT,
    ALTER COLUMN text_18 TYPE TEXT,
    ALTER COLUMN text_19 TYPE TEXT,
    ALTER COLUMN text_20 TYPE TEXT,
    ALTER COLUMN text_21 TYPE TEXT,
    ALTER COLUMN text_22 TYPE TEXT,
    ALTER COLUMN text_23 TYPE TEXT,
    ALTER COLUMN text_24 TYPE TEXT,
    ALTER COLUMN text_25 TYPE TEXT;
