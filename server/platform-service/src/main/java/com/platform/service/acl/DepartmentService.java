package com.platform.service.acl;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.department.*;
import com.platform.model.entity.AclDepartment;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.AclUserDepartment;
import com.platform.repository.acl.AclDepartmentRepository;
import com.platform.repository.acl.AclUserDepartmentRepository;
import com.platform.repository.acl.AclUserRepository;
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
public class DepartmentService {

    private final AclDepartmentRepository departmentRepo;
    private final AclUserDepartmentRepository userDeptRepo;
    private final AclUserRepository userRepo;

    // ---- Department CRUD ----

    public DepartmentResponse create(DepartmentRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();

        if (request.getDepartmentCode() != null && departmentRepo.existsByTenantIdAndDepartmentCode(tenantId, request.getDepartmentCode())) {
            throw new ValidationException("Department code already exists: " + request.getDepartmentCode());
        }

        AclDepartment dept = AclDepartment.builder()
            .tenantId(tenantId)
            .name(request.getName())
            .description(request.getDescription())
            .parentDepartmentId(request.getParentDepartmentId())
            .managerUserId(request.getManagerUserId())
            .departmentCode(request.getDepartmentCode())
            .createdBy(userId)
            .build();

        dept = departmentRepo.save(dept);
        log.info("Created department: id={}, name={}", dept.getId(), dept.getName());
        return toResponse(dept, null);
    }

    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclDepartment dept = getOrThrow(id, tenantId);

        dept.setName(request.getName());
        dept.setDescription(request.getDescription());
        dept.setParentDepartmentId(request.getParentDepartmentId());
        dept.setManagerUserId(request.getManagerUserId());
        dept.setDepartmentCode(request.getDepartmentCode());
        dept.setUpdatedBy(TenantContext.getUserId());

        return toResponse(departmentRepo.save(dept), null);
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclDepartment dept = getOrThrow(id, tenantId);
        int memberCount = userDeptRepo.findByTenantIdAndDepartmentId(tenantId, id).size();
        DepartmentResponse resp = toResponse(dept, memberCount);
        // Load children
        List<AclDepartment> children = departmentRepo.findByTenantIdAndParentDepartmentIdAndStatusNot(tenantId, id, "DELETED");
        resp.setChildren(children.stream().map(c -> toResponse(c, null)).toList());
        return resp;
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return departmentRepo.findByTenantIdAndStatusNot(tenantId, "DELETED")
            .stream().map(d -> toResponse(d, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> listRoots() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return departmentRepo.findByTenantIdAndParentDepartmentIdAndStatusNot(tenantId, null, "DELETED")
            .stream().map(d -> toResponse(d, null)).toList();
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclDepartment dept = getOrThrow(id, tenantId);
        dept.setStatus("DELETED");
        departmentRepo.save(dept);
        log.info("Deleted department: id={}", id);
    }

    // ---- Member Management ----

    public DepartmentMemberResponse addMember(Long departmentId, DepartmentMemberRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(departmentId, tenantId);

        // Check user exists
        AclUser user = userRepo.findByIdAndTenantIdAndStatusNot(request.getUserId(), tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("User", request.getUserId()));

        // Check not already a member
        if (userDeptRepo.findByTenantIdAndUserIdAndDepartmentId(tenantId, request.getUserId(), departmentId).isPresent()) {
            throw new ValidationException("User is already a member of this department");
        }

        AclUserDepartment membership = AclUserDepartment.builder()
            .tenantId(tenantId)
            .userId(request.getUserId())
            .departmentId(departmentId)
            .roleInDept(request.getRoleInDept() != null ? request.getRoleInDept() : "MEMBER")
            .isPrimary(request.getIsPrimary() != null ? request.getIsPrimary() : false)
            .assignedBy(TenantContext.getUserId())
            .build();

        membership = userDeptRepo.save(membership);

        return DepartmentMemberResponse.builder()
            .id(membership.getId())
            .userId(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .departmentId(departmentId)
            .roleInDept(membership.getRoleInDept())
            .isPrimary(membership.getIsPrimary())
            .assignedAt(membership.getAssignedAt() != null ? membership.getAssignedAt().toString() : null)
            .build();
    }

    public void removeMember(Long departmentId, Long userId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(departmentId, tenantId);
        userDeptRepo.deleteByTenantIdAndUserIdAndDepartmentId(tenantId, userId, departmentId);
    }

    @Transactional(readOnly = true)
    public List<DepartmentMemberResponse> getMembers(Long departmentId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(departmentId, tenantId);

        List<AclUserDepartment> memberships = userDeptRepo.findByTenantIdAndDepartmentId(tenantId, departmentId);
        List<Long> userIds = memberships.stream().map(AclUserDepartment::getUserId).toList();

        Map<Long, AclUser> userMap = userRepo.findAllById(userIds).stream()
            .collect(Collectors.toMap(AclUser::getId, u -> u));

        return memberships.stream().map(m -> {
            AclUser user = userMap.get(m.getUserId());
            return DepartmentMemberResponse.builder()
                .id(m.getId())
                .userId(m.getUserId())
                .username(user != null ? user.getUsername() : null)
                .email(user != null ? user.getEmail() : null)
                .departmentId(departmentId)
                .roleInDept(m.getRoleInDept())
                .isPrimary(m.getIsPrimary())
                .assignedAt(m.getAssignedAt() != null ? m.getAssignedAt().toString() : null)
                .build();
        }).toList();
    }

    // ---- Helpers ----

    private AclDepartment getOrThrow(Long id, Long tenantId) {
        return departmentRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("Department", id));
    }

    private DepartmentResponse toResponse(AclDepartment d, Integer memberCount) {
        return DepartmentResponse.builder()
            .id(d.getId())
            .tenantId(d.getTenantId())
            .name(d.getName())
            .description(d.getDescription())
            .parentDepartmentId(d.getParentDepartmentId())
            .managerUserId(d.getManagerUserId())
            .departmentCode(d.getDepartmentCode())
            .status(d.getStatus())
            .memberCount(memberCount)
            .createdAt(d.getCreatedAt() != null ? d.getCreatedAt().toString() : null)
            .updatedAt(d.getUpdatedAt() != null ? d.getUpdatedAt().toString() : null)
            .build();
    }
}
