-- ============================================================================
-- V30: Statistics Update (transactional — runs after V29 indexes are built)
-- Forces PostgreSQL query planner to use the new indexes from V29 immediately.
-- ============================================================================
ANALYZE data_entity;
ANALYZE meta_entity_definition;
ANALYZE meta_field_definition;
ANALYZE acl_user;
ANALYZE acl_role;
ANALYZE acl_entity_access;
ANALYZE acl_field_permission;
ANALYZE platform_event;
ANALYZE api_key;
ANALYZE audit_log;
ANALYZE aux_search_index;
