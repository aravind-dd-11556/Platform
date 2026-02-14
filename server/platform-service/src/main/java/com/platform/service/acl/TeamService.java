package com.platform.service.acl;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.team.*;
import com.platform.model.entity.AclTeam;
import com.platform.model.entity.AclTeamMember;
import com.platform.model.entity.AclUser;
import com.platform.repository.acl.AclTeamMemberRepository;
import com.platform.repository.acl.AclTeamRepository;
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
public class TeamService {

    private final AclTeamRepository teamRepo;
    private final AclTeamMemberRepository memberRepo;
    private final AclUserRepository userRepo;

    // ---- Team CRUD ----

    public TeamResponse create(TeamRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = TenantContext.getUserId();

        if (teamRepo.existsByTenantIdAndName(tenantId, request.getName())) {
            throw new ValidationException("Team name already exists: " + request.getName());
        }

        AclTeam team = AclTeam.builder()
            .tenantId(tenantId)
            .name(request.getName())
            .description(request.getDescription())
            .teamType(request.getTeamType() != null ? request.getTeamType() : "STANDARD")
            .ownerUserId(request.getOwnerUserId() != null ? request.getOwnerUserId() : userId)
            .createdBy(userId)
            .build();

        team = teamRepo.save(team);

        // Auto-add creator as first member (MANAGER)
        if (userId != null) {
            AclTeamMember ownerMembership = AclTeamMember.builder()
                .tenantId(tenantId)
                .teamId(team.getId())
                .userId(userId)
                .roleInTeam("MANAGER")
                .addedBy(userId)
                .build();
            memberRepo.save(ownerMembership);
        }

        log.info("Created team: id={}, name={}", team.getId(), team.getName());
        return toResponse(team, 1);
    }

    public TeamResponse update(Long id, TeamRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclTeam team = getOrThrow(id, tenantId);

        team.setName(request.getName());
        team.setDescription(request.getDescription());
        if (request.getTeamType() != null) team.setTeamType(request.getTeamType());
        if (request.getOwnerUserId() != null) team.setOwnerUserId(request.getOwnerUserId());
        team.setUpdatedBy(TenantContext.getUserId());

        return toResponse(teamRepo.save(team), null);
    }

    @Transactional(readOnly = true)
    public TeamResponse getById(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclTeam team = getOrThrow(id, tenantId);
        int memberCount = memberRepo.findByTenantIdAndTeamId(tenantId, id).size();
        return toResponse(team, memberCount);
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return teamRepo.findByTenantIdAndStatusNot(tenantId, "DELETED").stream()
            .map(t -> toResponse(t, null)).toList();
    }

    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        AclTeam team = getOrThrow(id, tenantId);
        team.setStatus("DELETED");
        teamRepo.save(team);
        log.info("Deleted team: id={}", id);
    }

    // ---- Member Management ----

    public TeamMemberResponse addMember(Long teamId, TeamMemberRequest request) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(teamId, tenantId);

        AclUser user = userRepo.findByIdAndTenantIdAndStatusNot(request.getUserId(), tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("User", request.getUserId()));

        if (memberRepo.findByTenantIdAndTeamIdAndUserId(tenantId, teamId, request.getUserId()).isPresent()) {
            throw new ValidationException("User is already a member of this team");
        }

        AclTeamMember membership = AclTeamMember.builder()
            .tenantId(tenantId)
            .teamId(teamId)
            .userId(request.getUserId())
            .roleInTeam(request.getRoleInTeam() != null ? request.getRoleInTeam() : "MEMBER")
            .addedBy(TenantContext.getUserId())
            .build();

        membership = memberRepo.save(membership);

        return TeamMemberResponse.builder()
            .id(membership.getId())
            .userId(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .teamId(teamId)
            .roleInTeam(membership.getRoleInTeam())
            .joinedAt(membership.getJoinedAt() != null ? membership.getJoinedAt().toString() : null)
            .build();
    }

    public void removeMember(Long teamId, Long userId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(teamId, tenantId);
        memberRepo.deleteByTenantIdAndTeamIdAndUserId(tenantId, teamId, userId);
    }

    @Transactional(readOnly = true)
    public List<TeamMemberResponse> getMembers(Long teamId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        getOrThrow(teamId, tenantId);

        List<AclTeamMember> memberships = memberRepo.findByTenantIdAndTeamId(tenantId, teamId);
        List<Long> userIds = memberships.stream().map(AclTeamMember::getUserId).toList();
        Map<Long, AclUser> userMap = userRepo.findAllById(userIds).stream()
            .collect(Collectors.toMap(AclUser::getId, u -> u));

        return memberships.stream().map(m -> {
            AclUser user = userMap.get(m.getUserId());
            return TeamMemberResponse.builder()
                .id(m.getId())
                .userId(m.getUserId())
                .username(user != null ? user.getUsername() : null)
                .email(user != null ? user.getEmail() : null)
                .teamId(teamId)
                .roleInTeam(m.getRoleInTeam())
                .joinedAt(m.getJoinedAt() != null ? m.getJoinedAt().toString() : null)
                .build();
        }).toList();
    }

    // ---- Helpers ----

    private AclTeam getOrThrow(Long id, Long tenantId) {
        return teamRepo.findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new EntityNotFoundException("Team", id));
    }

    private TeamResponse toResponse(AclTeam t, Integer memberCount) {
        return TeamResponse.builder()
            .id(t.getId())
            .tenantId(t.getTenantId())
            .name(t.getName())
            .description(t.getDescription())
            .teamType(t.getTeamType())
            .ownerUserId(t.getOwnerUserId())
            .status(t.getStatus())
            .memberCount(memberCount)
            .createdAt(t.getCreatedAt() != null ? t.getCreatedAt().toString() : null)
            .updatedAt(t.getUpdatedAt() != null ? t.getUpdatedAt().toString() : null)
            .build();
    }
}
