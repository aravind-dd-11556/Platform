-- Phase 12: Workflow Engine & Automation
-- Widen JSON columns from VARCHAR(500) to TEXT for conditions/actions storage

-- meta_workflow_rule: conditions and actions JSON columns
ALTER TABLE meta_workflow_rule ALTER COLUMN text_04 TYPE TEXT;
ALTER TABLE meta_workflow_rule ALTER COLUMN text_05 TYPE TEXT;

-- meta_workflow: conditions and steps JSON columns
ALTER TABLE meta_workflow ALTER COLUMN text_04 TYPE TEXT;
ALTER TABLE meta_workflow ALTER COLUMN text_05 TYPE TEXT;

-- data_workflow_instance: execution log JSON column
ALTER TABLE data_workflow_instance ALTER COLUMN text_03 TYPE TEXT;

-- Rule engine lookup: active rules by entity + trigger type
CREATE INDEX idx_mwr_entity_trigger ON meta_workflow_rule(tenant_id, bigint_01, text_02)
    WHERE status = 'ACTIVE';

-- Workflow lookup: active workflows by entity
CREATE INDEX idx_mw_entity_active ON meta_workflow(tenant_id, bigint_01)
    WHERE status = 'ACTIVE';

-- Workflow instance: lookup by rule/workflow ID
CREATE INDEX idx_dwi_rule ON data_workflow_instance(tenant_id, bigint_01)
    WHERE status = 'ACTIVE';

-- Approval: lookup by approver + pending status
CREATE INDEX idx_da_approver_pending ON data_approval(tenant_id, bigint_03)
    WHERE text_01 = 'PENDING' AND status = 'ACTIVE';

-- Approval: lookup by entity + record
CREATE INDEX idx_da_entity_record ON data_approval(tenant_id, entity_id, bigint_02)
    WHERE status = 'ACTIVE';
