package com.platform.service.enterprise;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.common.exception.ValidationException;
import com.platform.model.entity.enterprise.Portal;
import com.platform.model.entity.enterprise.PortalFeatureAccess;
import com.platform.model.entity.enterprise.PortalUser;
import com.platform.repository.enterprise.PortalFeatureAccessRepository;
import com.platform.repository.enterprise.PortalRepository;
import com.platform.repository.enterprise.PortalUserRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class PortalService {

    private final PortalRepository portalRepository;
    private final PortalUserRepository portalUserRepository;
    private final PortalFeatureAccessRepository featureAccessRepository;

    public Portal createPortal(String portalType, String portalName, String portalSlug, String customDomain,
                                Long organizationId, Map<String, Object> branding, Map<String, Object> authConfig,
                                Map<String, Object> features) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Check duplicate slug
        if (portalRepository.existsByPortalSlugAndTenantIdAndStatusNot(portalSlug, tenantId, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Portal", "portalSlug", portalSlug);
        }

        // Check duplicate custom domain
        if (customDomain != null && portalRepository.existsByCustomDomainAndStatusNot(customDomain, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Portal", "customDomain", customDomain);
        }

        Portal portal = Portal.builder()
                .tenantId(tenantId)
                .organizationId(organizationId)
                .portalType(com.platform.model.entity.enterprise.PortalType.valueOf(portalType))
                .portalName(portalName)
                .portalSlug(portalSlug)
                .customDomain(customDomain)
                .isActive(true)
                .branding(branding)
                .authConfig(authConfig)
                .features(features)
                .status(StatusConstants.ACTIVE)
                .createdBy(SecurityUtils.getCurrentUserId())
                .updatedBy(SecurityUtils.getCurrentUserId())
                .build();

        Portal saved = portalRepository.save(portal);
        log.info("Created portal: id={}, slug={}, type={}", saved.getId(), portalSlug, portalType);
        return saved;
    }

    public Portal updatePortal(Long id, String portalName, String customDomain, Map<String, Object> branding,
                                Map<String, Object> authConfig, Map<String, Object> features) {
        Portal portal = findEntity(id);

        if (portalName != null) {
            portal.setPortalName(portalName);
        }
        if (customDomain != null) {
            // Check if custom domain is already used by another portal
            if (portalRepository.existsByCustomDomainAndStatusNot(customDomain, StatusConstants.DELETED)) {
                Portal existing = portalRepository.findByCustomDomainAndStatusNot(customDomain, StatusConstants.DELETED).orElse(null);
                if (existing != null && !existing.getId().equals(id)) {
                    throw new DuplicateEntityException("Portal", "customDomain", customDomain);
                }
            }
            portal.setCustomDomain(customDomain);
        }
        if (branding != null) {
            portal.setBranding(branding);
        }
        if (authConfig != null) {
            portal.setAuthConfig(authConfig);
        }
        if (features != null) {
            portal.setFeatures(features);
        }

        portal.setUpdatedBy(SecurityUtils.getCurrentUserId());
        Portal saved = portalRepository.save(portal);
        log.info("Updated portal: id={}", id);
        return saved;
    }

    @Transactional(readOnly = true)
    public Portal getById(Long id) {
        return findEntity(id);
    }

    @Transactional(readOnly = true)
    public List<Portal> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return portalRepository.findAllByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public Portal getBySlug(String slug) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return portalRepository.findByPortalSlugAndTenantIdAndStatusNot(slug, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("Portal not found with slug: " + slug));
    }

    @Transactional(readOnly = true)
    public Portal getByCustomDomain(String domain) {
        return portalRepository.findByCustomDomainAndStatusNot(domain, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("Portal not found with customDomain: " + domain));
    }

    public void deletePortal(Long id) {
        Portal portal = findEntity(id);
        portal.setStatus(StatusConstants.DELETED);
        portal.setUpdatedBy(SecurityUtils.getCurrentUserId());
        portalRepository.save(portal);
        log.info("Deleted portal: id={}, slug={}", id, portal.getPortalSlug());
    }

    public PortalUser grantUserAccess(Long portalId, Long userId, String accessLevel) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Verify portal exists
        Portal portal = findEntity(portalId);

        // Check if user already has access
        if (portalUserRepository.existsByPortalIdAndUserIdAndStatusNot(portalId, userId, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("PortalUser", "userId", userId.toString());
        }

        PortalUser portalUser = PortalUser.builder()
                .tenantId(tenantId)
                .portalId(portalId)
                .userId(userId)
                .accessLevel(accessLevel)
                .grantedBy(SecurityUtils.getCurrentUserId())
                .status(StatusConstants.ACTIVE)
                .build();

        PortalUser saved = portalUserRepository.save(portalUser);
        log.info("Granted portal access: portalId={}, userId={}, level={}", portalId, userId, accessLevel);
        return saved;
    }

    public void revokeUserAccess(Long portalId, Long userId) {
        PortalUser portalUser = portalUserRepository.findByPortalIdAndUserIdAndStatusNot(portalId, userId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("PortalUser not found for portal: " + portalId + ", user: " + userId));

        portalUser.setStatus(StatusConstants.DELETED);
        portalUserRepository.save(portalUser);
        log.info("Revoked portal access: portalId={}, userId={}", portalId, userId);
    }

    @Transactional(readOnly = true)
    public List<PortalUser> listPortalUsers(Long portalId) {
        return portalUserRepository.findAllByPortalIdAndStatusNot(portalId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public List<PortalUser> listUserPortals(Long userId) {
        return portalUserRepository.findAllByUserIdAndStatusNot(userId, StatusConstants.DELETED);
    }

    public PortalFeatureAccess enableFeature(Long portalId, String featureCode) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Verify portal exists
        Portal portal = findEntity(portalId);

        // Check if feature already exists
        if (featureAccessRepository.existsByPortalIdAndFeatureCodeAndStatusNot(portalId, featureCode, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("PortalFeatureAccess", "featureCode", featureCode);
        }

        PortalFeatureAccess featureAccess = PortalFeatureAccess.builder()
                .tenantId(tenantId)
                .portalId(portalId)
                .featureCode(featureCode)
                .isEnabled(true)
                .status(StatusConstants.ACTIVE)
                .build();

        PortalFeatureAccess saved = featureAccessRepository.save(featureAccess);
        log.info("Enabled portal feature: portalId={}, featureCode={}", portalId, featureCode);
        return saved;
    }

    public void disableFeature(Long portalId, String featureCode) {
        PortalFeatureAccess featureAccess = featureAccessRepository.findByPortalIdAndFeatureCodeAndStatusNot(portalId, featureCode, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("PortalFeatureAccess not found with featureCode: " + featureCode));

        featureAccess.setStatus(StatusConstants.DELETED);
        featureAccessRepository.save(featureAccess);
        log.info("Disabled portal feature: portalId={}, featureCode={}", portalId, featureCode);
    }

    @Transactional(readOnly = true)
    public List<PortalFeatureAccess> listPortalFeatures(Long portalId) {
        return featureAccessRepository.findAllByPortalIdAndStatusNot(portalId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public boolean checkPortalAccess(Long portalId, Long userId) {
        return portalUserRepository.existsByPortalIdAndUserIdAndStatusNot(portalId, userId, StatusConstants.DELETED);
    }

    private Portal findEntity(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return portalRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Portal", id));
    }
}
