package com.platform.service.acl;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.territory.*;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.CrmTerritory;
import com.platform.model.entity.CrmTerritoryUser;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.acl.CrmTerritoryRepository;
import com.platform.repository.acl.CrmTerritoryUserRepository;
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
public class TerritoryService {

    private final CrmTerritoryRepository territoryRepo;
    private final CrmTerritoryUserRepository territoryUserRepo;
    private final AclUserRepository userRepo;

    // ---- Territory CRUD ----

    public TerritoryResponse create(TerritoryRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();

        if (request.getTerritoryCode() != null && territoryRepo.existsByTenantIdAndTerritoryCode(tenantId, request.getTerritoryCode())) {
            throw new ValidationException("Territory code already exists: " + request.getTerritoryCode());
        }

        CrmTerritory territory = CrmTerritory.builder()
            .tenantId(tenantId)
            .name(request.getName())
            .description(request.getDescription())
            .parentTerritoryId(request.getParentTerritoryId())
            .territoryType(request.getTerritoryType() != null ? request.getTerritoryType() : "REGION")
            .territoryCode(request.getTerritoryCode())
            .createdBy(userId)
            .build();

        territory = territoryRepo.save(territory);
        log.info("Created territory: id={}, name={}", territory.getId(), territory.getName());
        return toResponse(territory, null);
    }

    public TerritoryResponse update(Long id, TerritoryRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        CrmTerritory territory = getOrThrow(id, tenantId);

        territory.setName(request.getName());
        territory.setDescription(request.getDescription());
        territory.setParentTerritoryId(request.getParentTerritoryId());
        territory.setTerritoryType(request.getTerritoryType() != null ? request.getTerritoryType() : territory.getTerritoryType());
        territory.setTerritoryCode(request.getTerritoryCode());
        territory.setUpdatedBy(TenantContext.getUserId());

        return toResponse(territoryRepo.save(territory), null);
    }

    @Transactional(readOnly = true)
    public TerritoryResponse getById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        CrmTerritory territory = getOrThrow(id, tenantId);
        int userCount = territoryUserRepo.findByTenantIdAndTerritoryId(tenantId, id).size();
        TerritoryResponse resp = toResponse(territory, userCount);
        // Load children
        List<CrmTerritory> children = territoryRepo.findByTenantIdAndParentTerritoryIdAndStatusNot(tenantId, id, "DELETED");
        resp.setChildren(children.stream().map(c -> toResponse(c, null)).toList());
        return resp;
    }

    @Transactional(readOnly = true)
    public List<TerritoryResponse> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return territoryRepo.findByTenantIdAndStatusNot(tenantId, "DELETED")
            .stream().map(t -> toResponse(t, null)).toList();
    }

    @Transactional(readOnly = true)
    public List<TerritoryResponse> listRoots() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return territoryRepo.findByTenantIdAndParentTerritoryIdAndStatusNot(tenantId, null, "DELETED")
            .stream().map(t -> toResponse(t, null)).toList();
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        CrmTerritory territory = getOrThrow(id, tenantId);
        territory.setStatus("DELETED");
        territoryRepo.save(territory);
        log.info("Deleted territory: id={}", id);
    }

    // ---- User Assignment ----

    public TerritoryUserResponse assignUser(Long territoryId, TerritoryUserRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(territoryId, tenantId);

        AclUser user = userRepo.findByIdAndTenantIdAndStatusNot(request.getUserId(), tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("User", request.getUserId()));

        if (territoryUserRepo.findByTenantIdAndTerritoryIdAndUserId(tenantId, territoryId, request.getUserId()).isPresent()) {
            throw new ValidationException("User already assigned to this territory");
        }

        CrmTerritoryUser assignment = CrmTerritoryUser.builder()
            .tenantId(tenantId)
            .territoryId(territoryId)
            .userId(request.getUserId())
            .roleInTerritory(request.getRoleInTerritory() != null ? request.getRoleInTerritory() : "ASSIGNED")
            .assignedBy(TenantContext.getUserId())
            .build();

        assignment = territoryUserRepo.save(assignment);

        return TerritoryUserResponse.builder()
            .id(assignment.getId())
            .userId(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .territoryId(territoryId)
            .roleInTerritory(assignment.getRoleInTerritory())
            .assignedAt(assignment.getAssignedAt() != null ? assignment.getAssignedAt().toString() : null)
            .build();
    }

    public void removeUser(Long territoryId, Long userId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(territoryId, tenantId);
        territoryUserRepo.deleteByTenantIdAndTerritoryIdAndUserId(tenantId, territoryId, userId);
    }

    @Transactional(readOnly = true)
    public List<TerritoryUserResponse> getAssignedUsers(Long territoryId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(territoryId, tenantId);

        List<CrmTerritoryUser> assignments = territoryUserRepo.findByTenantIdAndTerritoryId(tenantId, territoryId);
        List<Long> userIds = assignments.stream().map(CrmTerritoryUser::getUserId).toList();
        Map<Long, AclUser> userMap = userRepo.findAllById(userIds).stream()
            .collect(Collectors.toMap(AclUser::getId, u -> u));

        return assignments.stream().map(a -> {
            AclUser user = userMap.get(a.getUserId());
            return TerritoryUserResponse.builder()
                .id(a.getId())
                .userId(a.getUserId())
                .username(user != null ? user.getUsername() : null)
                .email(user != null ? user.getEmail() : null)
                .territoryId(territoryId)
                .roleInTerritory(a.getRoleInTerritory())
                .assignedAt(a.getAssignedAt() != null ? a.getAssignedAt().toString() : null)
                .build();
        }).toList();
    }

    // ---- Helpers ----

    private CrmTerritory getOrThrow(Long id, Long tenantId) {
        return territoryRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("Territory", id));
    }

    private TerritoryResponse toResponse(CrmTerritory t, Integer userCount) {
        return TerritoryResponse.builder()
            .id(t.getId())
            .tenantId(t.getTenantId())
            .name(t.getName())
            .description(t.getDescription())
            .parentTerritoryId(t.getParentTerritoryId())
            .territoryType(t.getTerritoryType())
            .territoryCode(t.getTerritoryCode())
            .status(t.getStatus())
            .assignedUserCount(userCount)
            .createdAt(t.getCreatedAt() != null ? t.getCreatedAt().toString() : null)
            .updatedAt(t.getUpdatedAt() != null ? t.getUpdatedAt().toString() : null)
            .build();
    }
}
