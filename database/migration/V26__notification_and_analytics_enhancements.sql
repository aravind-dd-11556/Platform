-- V26: Notification & Analytics Enhancements
-- Adds indexes for in-app notifications, widens columns for approval chains & scheduled reports

-- ============================================================
-- data_notification: indexes for recipient lookup and unread count
-- ============================================================
CREATE INDEX idx_data_notification_recipient ON data_notification(tenant_id, bigint_01);
CREATE INDEX idx_data_notification_read ON data_notification(tenant_id, bigint_01, bigint_03);

-- Widen text columns for longer payloads (action URLs, metadata JSON)
ALTER TABLE data_notification ALTER COLUMN text_04 TYPE TEXT;
ALTER TABLE data_notification ALTER COLUMN text_05 TYPE TEXT;

-- ============================================================
-- data_approval: widen columns for approval chain JSON
-- ============================================================
ALTER TABLE data_approval ALTER COLUMN text_04 TYPE TEXT;
ALTER TABLE data_approval ALTER COLUMN text_05 TYPE TEXT;
ALTER TABLE data_approval ALTER COLUMN text_06 TYPE TEXT;
ALTER TABLE data_approval ALTER COLUMN text_07 TYPE TEXT;

-- Index for chain status lookups
CREATE INDEX idx_data_approval_chain_status ON data_approval(tenant_id, text_07);
-- Index for approver lookups (current step approver uses bigint_03)
CREATE INDEX idx_data_approval_approver ON data_approval(tenant_id, bigint_03, text_01);

-- ============================================================
-- meta_report: widen columns for schedule config
-- ============================================================
ALTER TABLE meta_report ALTER COLUMN text_10 TYPE TEXT;
ALTER TABLE meta_report ALTER COLUMN text_11 TYPE TEXT;
ALTER TABLE meta_report ALTER COLUMN text_12 TYPE TEXT;
ALTER TABLE meta_report ALTER COLUMN text_13 TYPE TEXT;
ALTER TABLE meta_report ALTER COLUMN text_14 TYPE TEXT;
