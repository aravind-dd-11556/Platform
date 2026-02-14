package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.constants.TenantConstants;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.RoleResponse;
import com.platform.model.dto.acl.UserResponse;
import com.platform.model.dto.acl.UserUpdateRequest;
import com.platform.model.entity.AclRole;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.AclUserRole;
import com.platform.model.entity.AclUserRoleId;
import com.platform.model.enums.EventType;
import com.platform.repository.acl.AclRoleRepository;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.acl.AclUserRoleRepository;
import com.platform.service.event.EventPublisherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AclUserService {

    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final EventPublisherService eventPublisher;

    @Transactional(readOnly = true)
    public Page<UserResponse> findAll(int page, int size, String sortBy, String sortDir) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        Sort sort = Sort.by(sortDir.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC, sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        return userRepository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED, pageable)
                .map(this::mapToUserResponse);
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", id));
        return mapToUserResponse(user);
    }

    public UserResponse update(Long id, UserUpdateRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", id));

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());
        if (request.getLocale() != null) user.setLocale(request.getLocale());
        if (request.getTimezone() != null) user.setTimezone(request.getTimezone());

        AclUser saved = userRepository.save(user);
        log.info("Updated user: id={}", saved.getId());
        eventPublisher.publishAuthEvent(EventType.USER_UPDATED, tenantId, null,
                id, null, java.util.Map.of("userId", id));
        return mapToUserResponse(saved);
    }

    public void delete(Long id) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", id));
        user.setStatus(StatusConstants.DELETED);
        userRepository.save(user);
        log.info("Soft-deleted user: id={}", id);
        eventPublisher.publishAuthEvent(EventType.USER_DELETED, tenantId, null,
                id, null, java.util.Map.of("userId", id));
    }

    public void assignRole(Long userId, Long roleId) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        AclRole role = roleRepository.findByIdAndTenantIdAndStatusNot(roleId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Role", roleId));

        if (user.getRoles().contains(role)) {
            throw new PlatformException("User already has this role");
        }

        AclUserRoleId userRoleId = new AclUserRoleId(userId, roleId, tenantId);
        AclUserRole userRole = AclUserRole.builder().id(userRoleId).build();
        userRoleRepository.save(userRole);

        log.info("Assigned role {} to user {}", roleId, userId);
        eventPublisher.publishAuthEvent(EventType.ROLE_ASSIGNED, tenantId, null,
                userId, roleId, java.util.Map.of("userId", userId, "roleId", roleId));
    }

    @Transactional
    public void removeRole(Long userId, Long roleId) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;
        userRoleRepository.deleteByIdUserIdAndIdRoleIdAndIdTenantId(userId, roleId, tenantId);
        log.info("Removed role {} from user {}", roleId, userId);
        eventPublisher.publishAuthEvent(EventType.ROLE_REVOKED, tenantId, null,
                userId, roleId, java.util.Map.of("userId", userId, "roleId", roleId));
    }

    private UserResponse mapToUserResponse(AclUser user) {
        List<RoleResponse> roles = user.getRoles().stream()
                .map(role -> RoleResponse.builder()
                        .id(role.getId())
                        .roleName(role.getRoleName())
                        .description(role.getDescription())
                        .isSystemRole(role.getIsSystemRole())
                        .status(role.getStatus())
                        .build())
                .toList();

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .locale(user.getLocale())
                .timezone(user.getTimezone())
                .lastLoginAt(user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : null)
                .status(user.getStatus())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : null)
                .roles(roles)
                .build();
    }
}
