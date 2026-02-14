package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.dbfirewall.cache.CacheNames;
import com.platform.model.dto.acl.FieldPermissionRequest;
import com.platform.model.dto.acl.FieldPermissionResponse;
import com.platform.model.entity.AclFieldPermission;
import com.platform.model.entity.AclRole;
import com.platform.model.entity.MetaFieldDefinition;
import com.platform.repository.acl.AclFieldPermissionRepository;
import com.platform.repository.acl.AclRoleRepository;
import com.platform.repository.meta.MetaEntityDefinitionRepository;
import com.platform.repository.meta.MetaFieldDefinitionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class FieldPermissionService {

    private final AclFieldPermissionRepository fieldPermRepo;
    private final MetaEntityDefinitionRepository entityDefRepo;
    private final MetaFieldDefinitionRepository fieldDefRepo;
    private final AclRoleRepository roleRepo;

    @Transactional(readOnly = true)
    public List<FieldPermissionResponse> getFieldPermissions(Long entityId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        validateEntityExists(entityId, tenantId);

        List<AclFieldPermission> perms = fieldPermRepo.findByTenantIdAndEntityId(tenantId, entityId);

        // Build lookup maps for field names and role names
        List<MetaFieldDefinition> fields = fieldDefRepo.findAllByTenantIdAndBigint02AndStatusNot(
                tenantId, entityId, StatusConstants.DELETED);
        Map<Long, String> fieldNameMap = fields.stream()
                .collect(Collectors.toMap(MetaFieldDefinition::getId, MetaFieldDefinition::getName));

        List<AclRole> roles = roleRepo.findAllByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED);
        Map<Long, String> roleNameMap = roles.stream()
                .collect(Collectors.toMap(AclRole::getId, AclRole::getRoleName));

        return perms.stream()
                .map(p -> FieldPermissionResponse.builder()
                        .id(p.getId())
                        .entityId(p.getEntityId())
                        .fieldId(p.getFieldId())
                        .fieldName(fieldNameMap.getOrDefault(p.getFieldId(), "unknown"))
                        .roleId(p.getRoleId())
                        .roleName(roleNameMap.getOrDefault(p.getRoleId(), "unknown"))
                        .canRead(p.getCanRead())
                        .canEdit(p.getCanEdit())
                        .build())
                .toList();
    }

    @Caching(evict = {
            @CacheEvict(value = CacheNames.FIELD_PERMISSIONS, allEntries = true),
            @CacheEvict(value = CacheNames.ENTITY_ACCESS, allEntries = true)
    })
    public List<FieldPermissionResponse> bulkUpsert(Long entityId, List<FieldPermissionRequest> requests) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();
        validateEntityExists(entityId, tenantId);

        List<FieldPermissionResponse> results = new ArrayList<>();

        for (FieldPermissionRequest req : requests) {
            AclFieldPermission perm = fieldPermRepo
                    .findByTenantIdAndEntityIdAndFieldIdAndRoleId(tenantId, entityId, req.getFieldId(), req.getRoleId())
                    .orElse(null);

            if (perm == null) {
                perm = new AclFieldPermission();
                perm.setTenantId(tenantId);
                perm.setEntityId(entityId);
                perm.setFieldId(req.getFieldId());
                perm.setRoleId(req.getRoleId());
                perm.setCreatedBy(userId);
            }

            perm.setCanRead(req.getCanRead());
            perm.setCanEdit(req.getCanEdit());
            perm.setUpdatedBy(userId);

            AclFieldPermission saved = fieldPermRepo.save(perm);
            results.add(mapToResponse(saved));
        }

        log.info("Bulk upserted {} field permissions for entityId={}", requests.size(), entityId);
        return results;
    }

    @Caching(evict = {
            @CacheEvict(value = CacheNames.FIELD_PERMISSIONS, allEntries = true),
            @CacheEvict(value = CacheNames.ENTITY_ACCESS, allEntries = true)
    })
    public void deleteFieldPermission(Long entityId, Long fieldId, Long roleId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        validateEntityExists(entityId, tenantId);

        AclFieldPermission perm = fieldPermRepo
                .findByTenantIdAndEntityIdAndFieldIdAndRoleId(tenantId, entityId, fieldId, roleId)
                .orElseThrow(() -> new EntityNotFoundException("FieldPermission", fieldId));

        fieldPermRepo.delete(perm);
        log.info("Deleted field permission: entityId={}, fieldId={}, roleId={}", entityId, fieldId, roleId);
    }

    private void validateEntityExists(Long entityId, Long tenantId) {
        entityDefRepo.findByIdAndTenantIdAndStatusNot(entityId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("EntityDefinition", entityId));
    }

    private FieldPermissionResponse mapToResponse(AclFieldPermission p) {
        return FieldPermissionResponse.builder()
                .id(p.getId())
                .entityId(p.getEntityId())
                .fieldId(p.getFieldId())
                .roleId(p.getRoleId())
                .canRead(p.getCanRead())
                .canEdit(p.getCanEdit())
                .build();
    }
}
