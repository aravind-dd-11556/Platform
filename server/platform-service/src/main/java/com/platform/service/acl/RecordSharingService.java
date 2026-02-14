package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.acl.RecordShareRequest;
import com.platform.model.dto.acl.RecordShareResponse;
import com.platform.model.entity.AclDepartment;
import com.platform.model.entity.AclEntityAccess;
import com.platform.model.entity.AclRole;
import com.platform.model.entity.AclTeam;
import com.platform.model.entity.AclUser;
import com.platform.repository.acl.AclDepartmentRepository;
import com.platform.repository.acl.AclEntityAccessRepository;
import com.platform.repository.acl.AclRoleRepository;
import com.platform.repository.acl.AclTeamRepository;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.data.DataEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class RecordSharingService {

    private final AclEntityAccessRepository entityAccessRepo;
    private final AclUserRepository userRepo;
    private final AclRoleRepository roleRepo;
    private final AclTeamRepository teamRepo;
    private final AclDepartmentRepository departmentRepo;
    private final DataEntityRepository dataEntityRepo;

    @Transactional(readOnly = true)
    public List<RecordShareResponse> getRecordShares(Long entityId, Long recordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        validateRecordExists(entityId, recordId, tenantId);

        List<AclEntityAccess> shares = entityAccessRepo.findByTenantIdAndEntityIdAndRecordId(
                tenantId, entityId, recordId);

        // Build lookup maps
        List<Long> userIds = shares.stream()
                .map(AclEntityAccess::getUserId)
                .filter(id -> id != null)
                .distinct().toList();
        Map<Long, String> usernameMap = userIds.isEmpty() ? Map.of() :
                userRepo.findAllById(userIds).stream()
                        .collect(Collectors.toMap(AclUser::getId, AclUser::getUsername));

        List<Long> roleIds = shares.stream()
                .map(AclEntityAccess::getRoleId)
                .filter(id -> id != null)
                .distinct().toList();
        Map<Long, String> roleNameMap = roleIds.isEmpty() ? Map.of() :
                roleRepo.findAllById(roleIds).stream()
                        .collect(Collectors.toMap(AclRole::getId, AclRole::getRoleName));

        List<Long> teamIds = shares.stream()
                .map(AclEntityAccess::getTeamId)
                .filter(id -> id != null)
                .distinct().toList();
        Map<Long, String> teamNameMap = teamIds.isEmpty() ? Map.of() :
                teamRepo.findAllById(teamIds).stream()
                        .collect(Collectors.toMap(AclTeam::getId, AclTeam::getName));

        List<Long> deptIds = shares.stream()
                .map(AclEntityAccess::getDepartmentId)
                .filter(id -> id != null)
                .distinct().toList();
        Map<Long, String> deptNameMap = deptIds.isEmpty() ? Map.of() :
                departmentRepo.findAllById(deptIds).stream()
                        .collect(Collectors.toMap(AclDepartment::getId, AclDepartment::getName));

        return shares.stream()
                .map(s -> RecordShareResponse.builder()
                        .id(s.getId())
                        .entityId(s.getEntityId())
                        .recordId(s.getRecordId())
                        .userId(s.getUserId())
                        .username(s.getUserId() != null ? usernameMap.get(s.getUserId()) : null)
                        .roleId(s.getRoleId())
                        .roleName(s.getRoleId() != null ? roleNameMap.get(s.getRoleId()) : null)
                        .teamId(s.getTeamId())
                        .teamName(s.getTeamId() != null ? teamNameMap.get(s.getTeamId()) : null)
                        .departmentId(s.getDepartmentId())
                        .departmentName(s.getDepartmentId() != null ? deptNameMap.get(s.getDepartmentId()) : null)
                        .accessType(s.getAccessType())
                        .createdAt(s.getCreatedAt() != null ? s.getCreatedAt().toString() : null)
                        .build())
                .toList();
    }

    public RecordShareResponse shareRecord(Long entityId, Long recordId, RecordShareRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long currentUserId = TenantContext.getUserId();
        validateRecordExists(entityId, recordId, tenantId);

        long targetCount = (request.getUserId() != null ? 1 : 0)
                + (request.getRoleId() != null ? 1 : 0)
                + (request.getTeamId() != null ? 1 : 0)
                + (request.getDepartmentId() != null ? 1 : 0);
        if (targetCount == 0) {
            throw new ValidationException("One of userId, roleId, teamId, or departmentId must be provided");
        }
        if (targetCount > 1) {
            throw new ValidationException("Provide exactly one of userId, roleId, teamId, or departmentId");
        }

        String accessType = request.getAccessType();
        if (!"ALLOW".equals(accessType) && !"DENY".equals(accessType)) {
            throw new ValidationException("accessType must be ALLOW or DENY");
        }

        AclEntityAccess access = new AclEntityAccess();
        access.setTenantId(tenantId);
        access.setEntityId(entityId);
        access.setRecordId(recordId);
        access.setUserId(request.getUserId());
        access.setRoleId(request.getRoleId());
        access.setTeamId(request.getTeamId());
        access.setDepartmentId(request.getDepartmentId());
        access.setAccessType(accessType);
        access.setCreatedBy(currentUserId);

        AclEntityAccess saved = entityAccessRepo.save(access);
        log.info("Shared record: entityId={}, recordId={}, userId={}, roleId={}, teamId={}, deptId={}, accessType={}",
                entityId, recordId, request.getUserId(), request.getRoleId(),
                request.getTeamId(), request.getDepartmentId(), accessType);

        return mapToResponse(saved);
    }

    public void unshareRecord(Long entityId, Long recordId, Long shareId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        validateRecordExists(entityId, recordId, tenantId);

        AclEntityAccess access = entityAccessRepo.findById(shareId)
                .filter(a -> a.getTenantId().equals(tenantId)
                        && a.getEntityId().equals(entityId)
                        && recordId.equals(a.getRecordId()))
                .orElseThrow(() -> new EntityNotFoundException("RecordShare", shareId));

        entityAccessRepo.delete(access);
        log.info("Unshared record: entityId={}, recordId={}, shareId={}", entityId, recordId, shareId);
    }

    private void validateRecordExists(Long entityId, Long recordId, Long tenantId) {
        dataEntityRepo.findByIdAndTenantIdAndEntityIdAndStatusNot(
                        recordId, tenantId, entityId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Record", recordId));
    }

    private RecordShareResponse mapToResponse(AclEntityAccess a) {
        return RecordShareResponse.builder()
                .id(a.getId())
                .entityId(a.getEntityId())
                .recordId(a.getRecordId())
                .userId(a.getUserId())
                .roleId(a.getRoleId())
                .teamId(a.getTeamId())
                .departmentId(a.getDepartmentId())
                .accessType(a.getAccessType())
                .createdAt(a.getCreatedAt() != null ? a.getCreatedAt().toString() : null)
                .build();
    }
}
