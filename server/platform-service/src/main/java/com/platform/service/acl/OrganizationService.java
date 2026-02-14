package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.*;
import com.platform.repository.acl.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class OrganizationService {

    private final OrganizationRepository orgRepository;
    private final SiteRepository siteRepository;
    private final UserOrganizationRepository userOrgRepository;
    private final CrossOrgAccessRepository crossOrgAccessRepository;

    // --- Organizations ---

    @Transactional(readOnly = true)
    public List<OrganizationResponse> listOrganizations(Long tenantId) {
        return orgRepository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED).stream()
                .map(this::mapOrgToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizationResponse getOrganization(Long id, Long tenantId) {
        return mapOrgToResponse(loadOrg(id, tenantId));
    }

    public OrganizationResponse createOrganization(Long tenantId, Long userId, OrganizationRequest request) {
        if (orgRepository.existsByTenantIdAndName(tenantId, request.getName())) {
            throw new DuplicateEntityException("Organization", "name", request.getName());
        }

        Organization org = Organization.builder()
                .tenantId(tenantId)
                .name(request.getName())
                .description(request.getDescription())
                .parentOrgId(request.getParentOrgId())
                .orgType(request.getOrgType() != null ? request.getOrgType() : "STANDARD")
                .createdBy(userId)
                .updatedBy(userId)
                .build();

        return mapOrgToResponse(orgRepository.save(org));
    }

    public OrganizationResponse updateOrganization(Long id, Long tenantId, Long userId, OrganizationRequest request) {
        Organization org = loadOrg(id, tenantId);
        org.setName(request.getName());
        org.setDescription(request.getDescription());
        org.setParentOrgId(request.getParentOrgId());
        if (request.getOrgType() != null) org.setOrgType(request.getOrgType());
        org.setUpdatedBy(userId);
        return mapOrgToResponse(orgRepository.save(org));
    }

    public void deleteOrganization(Long id, Long tenantId) {
        Organization org = loadOrg(id, tenantId);
        org.setStatus(StatusConstants.DELETED);
        orgRepository.save(org);
    }

    // --- Sites ---

    @Transactional(readOnly = true)
    public List<SiteResponse> listSites(Long orgId) {
        return siteRepository.findByOrgIdAndStatusNot(orgId, StatusConstants.DELETED).stream()
                .map(this::mapSiteToResponse)
                .toList();
    }

    public SiteResponse createSite(Long orgId, Long tenantId, Long userId, SiteRequest request) {
        loadOrg(orgId, tenantId); // verify org exists

        Site site = Site.builder()
                .tenantId(tenantId)
                .orgId(orgId)
                .name(request.getName())
                .address(request.getAddress())
                .city(request.getCity())
                .country(request.getCountry())
                .timezone(request.getTimezone())
                .createdBy(userId)
                .updatedBy(userId)
                .build();

        return mapSiteToResponse(siteRepository.save(site));
    }

    public SiteResponse updateSite(Long orgId, Long siteId, Long tenantId, Long userId, SiteRequest request) {
        loadOrg(orgId, tenantId);
        Site site = siteRepository.findByIdAndOrgIdAndStatusNot(siteId, orgId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Site", siteId));

        site.setName(request.getName());
        site.setAddress(request.getAddress());
        site.setCity(request.getCity());
        site.setCountry(request.getCountry());
        site.setTimezone(request.getTimezone());
        site.setUpdatedBy(userId);

        return mapSiteToResponse(siteRepository.save(site));
    }

    public void deleteSite(Long orgId, Long siteId, Long tenantId) {
        loadOrg(orgId, tenantId);
        Site site = siteRepository.findByIdAndOrgIdAndStatusNot(siteId, orgId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Site", siteId));
        site.setStatus(StatusConstants.DELETED);
        siteRepository.save(site);
    }

    // --- Members ---

    @Transactional(readOnly = true)
    public List<OrgMemberResponse> listMembers(Long orgId) {
        return userOrgRepository.findByIdOrgId(orgId).stream()
                .map(this::mapMemberToResponse)
                .toList();
    }

    public OrgMemberResponse addMember(Long orgId, Long tenantId, OrgMemberRequest request) {
        loadOrg(orgId, tenantId);

        UserOrganizationId id = new UserOrganizationId(request.getUserId(), orgId);
        if (userOrgRepository.existsById(id)) {
            throw new PlatformException("User is already a member of this organization",
                    HttpStatus.CONFLICT, "ALREADY_MEMBER");
        }

        UserOrganization uo = UserOrganization.builder()
                .id(id)
                .siteId(request.getSiteId())
                .roleInOrg(request.getRoleInOrg() != null ? request.getRoleInOrg() : "MEMBER")
                .build();

        return mapMemberToResponse(userOrgRepository.save(uo));
    }

    public void removeMember(Long orgId, Long userId, Long tenantId) {
        loadOrg(orgId, tenantId);
        UserOrganizationId id = new UserOrganizationId(userId, orgId);
        if (!userOrgRepository.existsById(id)) {
            throw new PlatformException("User is not a member of this organization",
                    HttpStatus.NOT_FOUND, "NOT_MEMBER");
        }
        userOrgRepository.deleteById(id);
    }

    // --- Cross-Org Access ---

    @Transactional(readOnly = true)
    public List<CrossOrgAccessResponse> listCrossOrgAccess(Long tenantId) {
        return crossOrgAccessRepository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED).stream()
                .map(this::mapCrossOrgToResponse)
                .toList();
    }

    public CrossOrgAccessResponse createCrossOrgAccess(Long tenantId, Long userId, CrossOrgAccessRequest request) {
        CrossOrgAccess access = CrossOrgAccess.builder()
                .tenantId(tenantId)
                .sourceOrgId(request.getSourceOrgId())
                .targetOrgId(request.getTargetOrgId())
                .accessLevel(request.getAccessLevel() != null ? request.getAccessLevel() : "READ")
                .grantedBy(userId)
                .expiresAt(request.getExpiresAt())
                .build();

        return mapCrossOrgToResponse(crossOrgAccessRepository.save(access));
    }

    public void deleteCrossOrgAccess(Long id, Long tenantId) {
        CrossOrgAccess access = crossOrgAccessRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Cross-org access", id));
        access.setStatus(StatusConstants.DELETED);
        crossOrgAccessRepository.save(access);
    }

    // --- Private helpers ---

    private Organization loadOrg(Long id, Long tenantId) {
        return orgRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Organization", id));
    }

    private OrganizationResponse mapOrgToResponse(Organization org) {
        return OrganizationResponse.builder()
                .id(org.getId())
                .name(org.getName())
                .description(org.getDescription())
                .parentOrgId(org.getParentOrgId())
                .orgType(org.getOrgType())
                .status(org.getStatus())
                .createdAt(org.getCreatedAt() != null ? org.getCreatedAt().toString() : null)
                .build();
    }

    private SiteResponse mapSiteToResponse(Site site) {
        return SiteResponse.builder()
                .id(site.getId())
                .orgId(site.getOrgId())
                .name(site.getName())
                .address(site.getAddress())
                .city(site.getCity())
                .country(site.getCountry())
                .timezone(site.getTimezone())
                .status(site.getStatus())
                .createdAt(site.getCreatedAt() != null ? site.getCreatedAt().toString() : null)
                .build();
    }

    private OrgMemberResponse mapMemberToResponse(UserOrganization uo) {
        return OrgMemberResponse.builder()
                .userId(uo.getId().getUserId())
                .orgId(uo.getId().getOrgId())
                .siteId(uo.getSiteId())
                .roleInOrg(uo.getRoleInOrg())
                .assignedAt(uo.getAssignedAt() != null ? uo.getAssignedAt().toString() : null)
                .build();
    }

    private CrossOrgAccessResponse mapCrossOrgToResponse(CrossOrgAccess access) {
        return CrossOrgAccessResponse.builder()
                .id(access.getId())
                .sourceOrgId(access.getSourceOrgId())
                .targetOrgId(access.getTargetOrgId())
                .accessLevel(access.getAccessLevel())
                .grantedBy(access.getGrantedBy())
                .expiresAt(access.getExpiresAt() != null ? access.getExpiresAt().toString() : null)
                .status(access.getStatus())
                .createdAt(access.getCreatedAt() != null ? access.getCreatedAt().toString() : null)
                .build();
    }
}
