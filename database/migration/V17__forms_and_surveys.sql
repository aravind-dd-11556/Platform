-- Phase 15: Forms & Surveys
-- Widen JSON columns on meta_form for form configs
ALTER TABLE meta_form ALTER COLUMN text_04 TYPE TEXT;  -- fieldsJson
ALTER TABLE meta_form ALTER COLUMN text_05 TYPE TEXT;  -- pagesJson
ALTER TABLE meta_form ALTER COLUMN text_06 TYPE TEXT;  -- conditionalLogicJson
ALTER TABLE meta_form ALTER COLUMN text_07 TYPE TEXT;  -- settingsJson

-- Indexes for public form lookup and listing
CREATE INDEX IF NOT EXISTS idx_meta_form_slug ON meta_form(text_08) WHERE status <> 'DELETED';
CREATE INDEX IF NOT EXISTS idx_meta_form_tenant_type ON meta_form(tenant_id, entity_type, status);
