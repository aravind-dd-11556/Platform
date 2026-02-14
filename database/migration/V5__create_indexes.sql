-- ============================================================================
-- V5: Indexes
-- PRD Section 5.2 - Indexing Strategy
-- ============================================================================

-- ---------------------------------------------------------------------------
-- META TABLES - Indexes on tenant_id, entity_type, status
-- ---------------------------------------------------------------------------
CREATE INDEX idx_meta_entity_def_tenant ON meta_entity_definition(tenant_id);
CREATE INDEX idx_meta_entity_def_status ON meta_entity_definition(tenant_id, status);
CREATE INDEX idx_meta_entity_def_type ON meta_entity_definition(tenant_id, entity_type);

CREATE INDEX idx_meta_field_def_tenant ON meta_field_definition(tenant_id);
CREATE INDEX idx_meta_field_def_status ON meta_field_definition(tenant_id, status);
CREATE INDEX idx_meta_field_def_type ON meta_field_definition(tenant_id, entity_type);

CREATE INDEX idx_meta_relationship_tenant ON meta_relationship(tenant_id);
CREATE INDEX idx_meta_relationship_status ON meta_relationship(tenant_id, status);

CREATE INDEX idx_meta_validation_rule_tenant ON meta_validation_rule(tenant_id);
CREATE INDEX idx_meta_validation_rule_status ON meta_validation_rule(tenant_id, status);

CREATE INDEX idx_meta_workflow_tenant ON meta_workflow(tenant_id);
CREATE INDEX idx_meta_workflow_status ON meta_workflow(tenant_id, status);

CREATE INDEX idx_meta_workflow_rule_tenant ON meta_workflow_rule(tenant_id);
CREATE INDEX idx_meta_workflow_rule_status ON meta_workflow_rule(tenant_id, status);

CREATE INDEX idx_meta_ui_config_tenant ON meta_ui_config(tenant_id);
CREATE INDEX idx_meta_ui_config_status ON meta_ui_config(tenant_id, status);

CREATE INDEX idx_meta_dashboard_tenant ON meta_dashboard(tenant_id);
CREATE INDEX idx_meta_dashboard_status ON meta_dashboard(tenant_id, status);

CREATE INDEX idx_meta_report_tenant ON meta_report(tenant_id);
CREATE INDEX idx_meta_report_status ON meta_report(tenant_id, status);

CREATE INDEX idx_meta_form_tenant ON meta_form(tenant_id);
CREATE INDEX idx_meta_form_status ON meta_form(tenant_id, status);

CREATE INDEX idx_meta_doc_template_tenant ON meta_document_template(tenant_id);
CREATE INDEX idx_meta_doc_template_status ON meta_document_template(tenant_id, status);

CREATE INDEX idx_meta_ai_model_tenant ON meta_ai_model(tenant_id);
CREATE INDEX idx_meta_ai_model_status ON meta_ai_model(tenant_id, status);

-- ---------------------------------------------------------------------------
-- DATA TABLES - Indexes on tenant_id, entity_id, status
-- ---------------------------------------------------------------------------
CREATE INDEX idx_data_entity_tenant ON data_entity(tenant_id);
CREATE INDEX idx_data_entity_entity ON data_entity(tenant_id, entity_id);
CREATE INDEX idx_data_entity_status ON data_entity(tenant_id, entity_id, status);
CREATE INDEX idx_data_entity_parent ON data_entity(parent_id) WHERE parent_id IS NOT NULL;

CREATE INDEX idx_data_entity_history_tenant ON data_entity_history(tenant_id);
CREATE INDEX idx_data_entity_history_original ON data_entity_history(original_id);
CREATE INDEX idx_data_entity_history_entity ON data_entity_history(tenant_id, entity_id);

CREATE INDEX idx_data_entity_audit_tenant ON data_entity_audit(tenant_id);
CREATE INDEX idx_data_entity_audit_record ON data_entity_audit(tenant_id, entity_id, record_id);
CREATE INDEX idx_data_entity_audit_action ON data_entity_audit(action);
CREATE INDEX idx_data_entity_audit_changed_at ON data_entity_audit(changed_at);

CREATE INDEX idx_data_wf_instance_tenant ON data_workflow_instance(tenant_id);
CREATE INDEX idx_data_wf_instance_entity ON data_workflow_instance(tenant_id, entity_id);
CREATE INDEX idx_data_wf_instance_status ON data_workflow_instance(tenant_id, status);

CREATE INDEX idx_data_wf_history_tenant ON data_workflow_history(tenant_id);
CREATE INDEX idx_data_wf_history_entity ON data_workflow_history(tenant_id, entity_id);

CREATE INDEX idx_data_approval_tenant ON data_approval(tenant_id);
CREATE INDEX idx_data_approval_entity ON data_approval(tenant_id, entity_id);
CREATE INDEX idx_data_approval_status ON data_approval(tenant_id, status);

CREATE INDEX idx_data_task_tenant ON data_task(tenant_id);
CREATE INDEX idx_data_task_entity ON data_task(tenant_id, entity_id);
CREATE INDEX idx_data_task_status ON data_task(tenant_id, status);

CREATE INDEX idx_data_notification_tenant ON data_notification(tenant_id);
CREATE INDEX idx_data_notification_entity ON data_notification(tenant_id, entity_id);
CREATE INDEX idx_data_notification_status ON data_notification(tenant_id, status);

-- ---------------------------------------------------------------------------
-- AUXILIARY TABLES - Indexes
-- ---------------------------------------------------------------------------
CREATE INDEX idx_aux_large_text_record ON aux_large_text(tenant_id, entity_id, record_id);
CREATE INDEX idx_aux_large_text_field ON aux_large_text(record_id, field_name);

CREATE INDEX idx_aux_index_record ON aux_index(tenant_id, entity_id, record_id);
CREATE INDEX idx_aux_index_search ON aux_index USING GIN(search_vector);

CREATE INDEX idx_aux_lookup_type ON aux_lookup(tenant_id, lookup_type);
CREATE INDEX idx_aux_lookup_key ON aux_lookup(tenant_id, lookup_type, lookup_key);
CREATE INDEX idx_aux_lookup_parent ON aux_lookup(parent_lookup_id) WHERE parent_lookup_id IS NOT NULL;

CREATE INDEX idx_aux_relationship_source ON aux_relationship(tenant_id, source_entity_id, source_record_id);
CREATE INDEX idx_aux_relationship_target ON aux_relationship(tenant_id, target_entity_id, target_record_id);
CREATE INDEX idx_aux_relationship_type ON aux_relationship(relationship_type);

CREATE INDEX idx_aux_file_record ON aux_file(tenant_id, entity_id, record_id);
CREATE INDEX idx_aux_file_field ON aux_file(record_id, field_name);

CREATE INDEX idx_aux_formula_cache_record ON aux_formula_cache(tenant_id, entity_id, record_id);
CREATE INDEX idx_aux_formula_cache_field ON aux_formula_cache(record_id, formula_field_id);
CREATE INDEX idx_aux_formula_cache_stale ON aux_formula_cache(is_stale) WHERE is_stale = TRUE;

CREATE INDEX idx_aux_search_index_record ON aux_search_index(tenant_id, entity_id, record_id);
CREATE INDEX idx_aux_search_index_search ON aux_search_index USING GIN(search_text);

-- ---------------------------------------------------------------------------
-- ACCESS CONTROL TABLES - Indexes
-- ---------------------------------------------------------------------------
CREATE INDEX idx_acl_user_tenant ON acl_user(tenant_id);
CREATE INDEX idx_acl_user_status ON acl_user(tenant_id, status);
CREATE INDEX idx_acl_user_email ON acl_user(email);

CREATE INDEX idx_acl_role_tenant ON acl_role(tenant_id);
CREATE INDEX idx_acl_role_parent ON acl_role(parent_role_id) WHERE parent_role_id IS NOT NULL;

CREATE INDEX idx_acl_user_role_user ON acl_user_role(user_id);
CREATE INDEX idx_acl_user_role_role ON acl_user_role(role_id);
CREATE INDEX idx_acl_user_role_tenant ON acl_user_role(tenant_id);

CREATE INDEX idx_acl_entity_access_tenant ON acl_entity_access(tenant_id);
CREATE INDEX idx_acl_entity_access_entity ON acl_entity_access(tenant_id, entity_id);
CREATE INDEX idx_acl_entity_access_user ON acl_entity_access(user_id) WHERE user_id IS NOT NULL;
CREATE INDEX idx_acl_entity_access_role ON acl_entity_access(role_id) WHERE role_id IS NOT NULL;
