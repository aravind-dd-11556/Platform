package com.platform.service.acl;

import com.platform.dbfirewall.cache.CacheNames;
import com.platform.model.entity.AclEntityAccess;
import com.platform.model.entity.AclFieldPermission;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.acl.AclEntityAccessRepository;
import com.platform.repository.acl.AclFieldPermissionRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class RecordSecurityService {

    private final AclEntityAccessRepository entityAccessRepo;
    private final AclFieldPermissionRepository fieldPermRepo;

    // --- Record Access Scope (for list views) ---

    public RecordAccessScope getRecordAccessScope(Long tenantId, Long entityId, Long userId, List<Long> roleIds) {
        if (isAdmin()) return RecordAccessScope.ALL;

        // Check entity-level rules (recordId IS NULL)
        List<AclEntityAccess> userEntityRules =
                entityAccessRepo.findByTenantIdAndEntityIdAndUserIdAndRecordIdIsNull(tenantId, entityId, userId);
        List<AclEntityAccess> roleEntityRules = (roleIds != null && !roleIds.isEmpty())
                ? entityAccessRepo.findByTenantIdAndEntityIdAndRoleIdInAndRecordIdIsNull(tenantId, entityId, roleIds)
                : List.of();

        List<AclEntityAccess> allEntityRules = new ArrayList<>();
        allEntityRules.addAll(userEntityRules);
        allEntityRules.addAll(roleEntityRules);

        // If no entity-level rules exist, open-by-default → ALL access
        if (allEntityRules.isEmpty()) {
            return RecordAccessScope.ALL;
        }

        // DENY at entity level → no access at all
        boolean hasDeny = allEntityRules.stream().anyMatch(r -> "DENY".equals(r.getAccessType()));
        if (hasDeny) {
            return new RecordAccessScope(RecordAccessScope.ScopeType.NONE, Set.of());
        }

        // Entity-level ALLOW exists → user has blanket access
        boolean hasAllow = allEntityRules.stream().anyMatch(r -> "ALLOW".equals(r.getAccessType()));
        if (hasAllow) {
            return RecordAccessScope.ALL;
        }

        // No blanket grant → filter by ownership + explicit record grants
        Set<Long> grantedIds = new HashSet<>();
        grantedIds.addAll(entityAccessRepo.findGrantedRecordIdsForUser(tenantId, entityId, userId));
        if (roleIds != null && !roleIds.isEmpty()) {
            grantedIds.addAll(entityAccessRepo.findGrantedRecordIdsForRoles(tenantId, entityId, roleIds));
        }

        return new RecordAccessScope(RecordAccessScope.ScopeType.FILTERED, grantedIds);
    }

    // --- Record-Level Access Check (single record) ---

    public void checkRecordAccess(Long tenantId, Long entityId, Long recordId,
                                   Long userId, List<Long> roleIds, String action, Long createdBy) {
        if (isAdmin()) return;

        // Owner always has access
        if (userId != null && userId.equals(createdBy)) return;

        // Check entity-level rules
        List<AclEntityAccess> entityRules = loadEntityLevelRules(tenantId, entityId, userId, roleIds);

        // Open-by-default: no rules → allow
        if (entityRules.isEmpty()) {
            // Also check record-level rules
            List<AclEntityAccess> recordRules = loadRecordLevelRules(tenantId, entityId, recordId, userId, roleIds);
            if (recordRules.isEmpty()) return; // No rules at all → allow
            // Record rules exist but no entity rules → check record rules
            if (hasAccess(recordRules)) return;
            throw new AccessDeniedException("Access denied to record " + recordId);
        }

        // DENY at entity level
        if (entityRules.stream().anyMatch(r -> "DENY".equals(r.getAccessType()))) {
            throw new AccessDeniedException("Access denied to entity " + entityId);
        }

        // Entity-level ALLOW → allowed
        if (entityRules.stream().anyMatch(r -> "ALLOW".equals(r.getAccessType()))) return;

        // Check record-level rules
        List<AclEntityAccess> recordRules = loadRecordLevelRules(tenantId, entityId, recordId, userId, roleIds);
        if (!recordRules.isEmpty() && hasAccess(recordRules)) return;

        throw new AccessDeniedException("Access denied to record " + recordId);
    }

    // --- Entity-Level Access Check (for CREATE) ---

    public void checkEntityAccess(Long tenantId, Long entityId, Long userId, List<Long> roleIds, String action) {
        if (isAdmin()) return;

        List<AclEntityAccess> entityRules = loadEntityLevelRules(tenantId, entityId, userId, roleIds);

        // Open-by-default: no rules → allow
        if (entityRules.isEmpty()) return;

        // DENY takes precedence
        if (entityRules.stream().anyMatch(r -> "DENY".equals(r.getAccessType()))) {
            throw new AccessDeniedException("Access denied: cannot " + action + " on entity " + entityId);
        }

        if (entityRules.stream().anyMatch(r -> "ALLOW".equals(r.getAccessType()))) return;

        throw new AccessDeniedException("Access denied: cannot " + action + " on entity " + entityId);
    }

    // --- Field-Level Checks ---

    @Cacheable(value = CacheNames.FIELD_PERMISSIONS,
               key = "#tenantId + ':read:' + #entityId + ':' + (#roleIds != null ? #roleIds.hashCode() : 0)")
    public Set<String> getReadableFieldNames(Long tenantId, Long entityId, List<Long> roleIds,
                                              List<MetaFieldDefinition> allFields) {
        if (isAdmin()) return allFieldNames(allFields);

        List<AclFieldPermission> perms = (roleIds != null && !roleIds.isEmpty())
                ? fieldPermRepo.findByTenantIdAndEntityIdAndRoleIdIn(tenantId, entityId, roleIds)
                : List.of();

        // Open-by-default: no field permission rules → all fields readable
        if (perms.isEmpty()) return allFieldNames(allFields);

        // Build map: fieldId → canRead (union across roles: true if ANY role allows read)
        Map<Long, Boolean> fieldReadMap = new HashMap<>();
        for (AclFieldPermission perm : perms) {
            fieldReadMap.merge(perm.getFieldId(), perm.getCanRead(), (a, b) -> a || b);
        }

        // Match fieldIds to field names
        Set<String> readable = new HashSet<>();
        for (MetaFieldDefinition fd : allFields) {
            Boolean canRead = fieldReadMap.get(fd.getId());
            if (canRead == null || canRead) {
                // Field not in permission rules → allowed (open-by-default per field)
                readable.add(fd.getName());
            }
        }
        return readable;
    }

    @Cacheable(value = CacheNames.FIELD_PERMISSIONS,
               key = "#tenantId + ':write:' + #entityId + ':' + (#roleIds != null ? #roleIds.hashCode() : 0)")
    public Set<String> getWritableFieldNames(Long tenantId, Long entityId, List<Long> roleIds,
                                              List<MetaFieldDefinition> allFields) {
        if (isAdmin()) return allFieldNames(allFields);

        List<AclFieldPermission> perms = (roleIds != null && !roleIds.isEmpty())
                ? fieldPermRepo.findByTenantIdAndEntityIdAndRoleIdIn(tenantId, entityId, roleIds)
                : List.of();

        if (perms.isEmpty()) return allFieldNames(allFields);

        Map<Long, Boolean> fieldEditMap = new HashMap<>();
        for (AclFieldPermission perm : perms) {
            fieldEditMap.merge(perm.getFieldId(), perm.getCanEdit(), (a, b) -> a || b);
        }

        Set<String> writable = new HashSet<>();
        for (MetaFieldDefinition fd : allFields) {
            Boolean canEdit = fieldEditMap.get(fd.getId());
            if (canEdit == null || canEdit) {
                writable.add(fd.getName());
            }
        }
        return writable;
    }

    // --- Helpers ---

    private boolean isAdmin() {
        return SecurityUtils.hasRole("ADMIN");
    }

    private Set<String> allFieldNames(List<MetaFieldDefinition> fields) {
        return fields.stream().map(MetaFieldDefinition::getName).collect(Collectors.toSet());
    }

    private List<AclEntityAccess> loadEntityLevelRules(Long tenantId, Long entityId,
                                                        Long userId, List<Long> roleIds) {
        List<AclEntityAccess> rules = new ArrayList<>();
        rules.addAll(entityAccessRepo.findByTenantIdAndEntityIdAndUserIdAndRecordIdIsNull(tenantId, entityId, userId));
        if (roleIds != null && !roleIds.isEmpty()) {
            rules.addAll(entityAccessRepo.findByTenantIdAndEntityIdAndRoleIdInAndRecordIdIsNull(tenantId, entityId, roleIds));
        }
        return rules;
    }

    private List<AclEntityAccess> loadRecordLevelRules(Long tenantId, Long entityId, Long recordId,
                                                        Long userId, List<Long> roleIds) {
        List<AclEntityAccess> rules = new ArrayList<>();
        rules.addAll(entityAccessRepo.findByTenantIdAndEntityIdAndRecordIdAndUserId(
                tenantId, entityId, recordId, userId));
        if (roleIds != null && !roleIds.isEmpty()) {
            rules.addAll(entityAccessRepo.findByTenantIdAndEntityIdAndRecordIdAndRoleIdIn(
                    tenantId, entityId, recordId, roleIds));
        }
        return rules;
    }

    private boolean hasAccess(List<AclEntityAccess> rules) {
        if (rules.stream().anyMatch(r -> "DENY".equals(r.getAccessType()))) return false;
        return rules.stream().anyMatch(r -> "ALLOW".equals(r.getAccessType()));
    }

    // --- Scope type for list queries ---

    public record RecordAccessScope(ScopeType type, Set<Long> grantedRecordIds) {
        public static final RecordAccessScope ALL = new RecordAccessScope(ScopeType.ALL, Set.of());

        public enum ScopeType { ALL, FILTERED, NONE }
    }
}
