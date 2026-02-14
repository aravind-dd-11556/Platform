package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.constants.TenantConstants;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.RoleCreateRequest;
import com.platform.model.dto.acl.RoleResponse;
import com.platform.model.entity.AclRole;
import com.platform.repository.acl.AclRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AclRoleService {

    private final AclRoleRepository roleRepository;

    @Transactional(readOnly = true)
    public Page<RoleResponse> findAll(int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        Sort sort = Sort.by(sortDir.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        return roleRepository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED, pageable)
                .map(this::mapToRoleResponse);
    }

    @Transactional(readOnly = true)
    public RoleResponse findById(Long id) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclRole role = roleRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Role", id));
        return mapToRoleResponse(role);
    }

    public RoleResponse create(RoleCreateRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        if (roleRepository.existsByRoleNameAndTenantId(request.getRoleName(), tenantId)) {
            throw new DuplicateEntityException("Role", "roleName", request.getRoleName());
        }

        AclRole role = AclRole.builder()
                .tenantId(tenantId)
                .roleName(request.getRoleName())
                .description(request.getDescription())
                .parentRoleId(request.getParentRoleId())
                .isSystemRole(false)
                .status(StatusConstants.ACTIVE)
                .build();

        AclRole saved = roleRepository.save(role);
        log.info("Created role: id={}, name={}", saved.getId(), saved.getRoleName());
        return mapToRoleResponse(saved);
    }

    public RoleResponse update(Long id, RoleCreateRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclRole role = roleRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Role", id));

        if (Boolean.TRUE.equals(role.getIsSystemRole())) {
            throw new PlatformException("System roles cannot be updated",
                    HttpStatus.BAD_REQUEST, "SYSTEM_ROLE");
        }

        role.setRoleName(request.getRoleName());
        if (request.getDescription() != null) role.setDescription(request.getDescription());
        if (request.getParentRoleId() != null) role.setParentRoleId(request.getParentRoleId());

        AclRole saved = roleRepository.save(role);
        log.info("Updated role: id={}, name={}", saved.getId(), saved.getRoleName());
        return mapToRoleResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclRole role = roleRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Role", id));

        if (Boolean.TRUE.equals(role.getIsSystemRole())) {
            throw new PlatformException("System roles cannot be deleted",
                    HttpStatus.BAD_REQUEST, "SYSTEM_ROLE");
        }

        role.setStatus(StatusConstants.DELETED);
        roleRepository.save(role);
        log.info("Soft-deleted role: id={}", id);
    }

    private RoleResponse mapToRoleResponse(AclRole role) {
        return RoleResponse.builder()
                .id(role.getId())
                .roleName(role.getRoleName())
                .description(role.getDescription())
                .isSystemRole(role.getIsSystemRole())
                .status(role.getStatus())
                .build();
    }
}
