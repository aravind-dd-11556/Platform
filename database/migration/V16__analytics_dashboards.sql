-- ============================================================================
-- V16: Analytics & Dashboards
-- Widen JSON columns on meta_dashboard and meta_report for configs
-- PRD Section 15.5, 8.2.8
-- ============================================================================

-- meta_dashboard: widen columns for widget/layout JSON storage
ALTER TABLE meta_dashboard ALTER COLUMN text_03 TYPE TEXT;  -- widgetsJson
ALTER TABLE meta_dashboard ALTER COLUMN text_04 TYPE TEXT;  -- layoutJson

-- meta_report: widen columns for report config JSON storage
ALTER TABLE meta_report ALTER COLUMN text_04 TYPE TEXT;     -- columnsJson
ALTER TABLE meta_report ALTER COLUMN text_05 TYPE TEXT;     -- filterJson
ALTER TABLE meta_report ALTER COLUMN text_06 TYPE TEXT;     -- groupByJson
ALTER TABLE meta_report ALTER COLUMN text_07 TYPE TEXT;     -- sortJson
