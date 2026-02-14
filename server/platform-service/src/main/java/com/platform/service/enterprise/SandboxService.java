package com.platform.service.enterprise;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.common.exception.ValidationException;
import com.platform.model.entity.enterprise.*;
import com.platform.repository.enterprise.SandboxConfigRepository;
import com.platform.repository.enterprise.SandboxPromotionRepository;
import com.platform.repository.enterprise.SandboxRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class SandboxService {

    private final SandboxRepository sandboxRepository;
    private final SandboxConfigRepository configRepository;
    private final SandboxPromotionRepository promotionRepository;

    // Original tenant ID storage for context switching
    private static final ThreadLocal<Long> originalTenantId = new ThreadLocal<>();

    public Sandbox createSandbox(String sandboxType, String sandboxName, String sandboxSlug, Long organizationId,
                                  Boolean autoResetEnabled, Integer resetIntervalDays, Integer expiresInDays) {
        Long tenantId = TenantContext.getTenantIdOrDefault();

        // Check duplicate slug
        if (sandboxRepository.existsBySandboxSlugAndTenantIdAndStatusNot(sandboxSlug, tenantId, StatusConstants.DELETED)) {
            throw new DuplicateEntityException("Sandbox", "sandboxSlug", sandboxSlug);
        }

        Sandbox sandbox = Sandbox.builder()
                .tenantId(tenantId)
                .organizationId(organizationId)
                .sandboxType(com.platform.model.entity.enterprise.SandboxType.valueOf(sandboxType))
                .sandboxName(sandboxName)
                .sandboxSlug(sandboxSlug)
                .sourceTenantId(null) // Fresh sandbox
                .isActive(true)
                .autoResetEnabled(autoResetEnabled != null ? autoResetEnabled : false)
                .resetIntervalDays(resetIntervalDays)
                .expiresAt(expiresInDays != null ? Instant.now().plus(expiresInDays, ChronoUnit.DAYS) : null)
                .status(StatusConstants.ACTIVE)
                .createdBy(SecurityUtils.getCurrentUserId())
                .updatedBy(SecurityUtils.getCurrentUserId())
                .build();

        Sandbox saved = sandboxRepository.save(sandbox);
        log.info("Created sandbox: id={}, slug={}, type={}", saved.getId(), sandboxSlug, sandboxType);
        return saved;
    }

    public Sandbox copySandboxFromTenant(Long sourceTenantId, String sandboxName, String sandboxSlug, String sandboxType) {
        Long currentTenantId = TenantContext.getTenantIdOrDefault();

        // Create sandbox record
        Sandbox sandbox = createSandbox(sandboxType, sandboxName, sandboxSlug, null, false, null, null);
        sandbox.setSourceTenantId(sourceTenantId);
        Sandbox saved = sandboxRepository.save(sandbox);

        // Calculate sandbox tenant ID (9000 + sandboxId)
        Long sandboxTenantId = 9000L + saved.getId();

        // TODO: Implement actual data copy from sourceTenantId to sandboxTenantId
        // This would involve copying all data_* tables, meta tables, etc.
        // For now, this is a placeholder

        log.info("Copied sandbox from tenant: sandboxId={}, sourceTenantId={}, sandboxTenantId={}",
                saved.getId(), sourceTenantId, sandboxTenantId);
        return saved;
    }

    public void seedSandbox(Long sandboxId, String seedType) {
        Sandbox sandbox = findEntity(sandboxId);
        Long sandboxTenantId = 9000L + sandboxId;

        // TODO: Implement seed data creation based on seedType
        // - BASIC: Minimal sample data
        // - COMPREHENSIVE: Full sample dataset
        // - DEMO: Demo-ready data

        if (sandbox.getMetadata() == null) {
            sandbox.setMetadata(new java.util.HashMap<>());
        }
        sandbox.getMetadata().put("seeded", true);
        sandbox.getMetadata().put("seedType", seedType);
        sandbox.getMetadata().put("seededAt", Instant.now().toString());
        sandboxRepository.save(sandbox);

        log.info("Seeded sandbox: id={}, seedType={}", sandboxId, seedType);
    }

    public void resetSandbox(Long sandboxId) {
        Sandbox sandbox = findEntity(sandboxId);
        Long sandboxTenantId = 9000L + sandboxId;

        // TODO: Implement actual data deletion for sandboxTenantId
        // This would involve deleting all records from data_* tables, etc.

        sandbox.setLastResetAt(Instant.now());
        sandbox.setUpdatedBy(SecurityUtils.getCurrentUserId());
        sandboxRepository.save(sandbox);

        log.info("Reset sandbox: id={}, lastResetAt={}", sandboxId, sandbox.getLastResetAt());
    }

    @Transactional(readOnly = true)
    public Sandbox getById(Long id) {
        return findEntity(id);
    }

    @Transactional(readOnly = true)
    public List<Sandbox> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return sandboxRepository.findAllByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED);
    }

    @Transactional(readOnly = true)
    public Sandbox getBySlug(String slug) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return sandboxRepository.findBySandboxSlugAndTenantIdAndStatusNot(slug, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("Sandbox not found with slug: " + slug));
    }

    public void deleteSandbox(Long id) {
        Sandbox sandbox = findEntity(id);
        sandbox.setStatus(StatusConstants.DELETED);
        sandbox.setIsActive(false);
        sandbox.setUpdatedBy(SecurityUtils.getCurrentUserId());
        sandboxRepository.save(sandbox);
        log.info("Deleted sandbox: id={}, slug={}", id, sandbox.getSandboxSlug());
    }

    public void switchToSandbox(Long sandboxId) {
        Sandbox sandbox = findEntity(sandboxId);
        Long sandboxTenantId = 9000L + sandboxId;

        // Store original tenant ID
        Long currentTenantId = TenantContext.getTenantId();
        originalTenantId.set(currentTenantId);

        // Switch to sandbox tenant
        TenantContext.setTenantId(sandboxTenantId);

        log.info("Switched to sandbox: sandboxId={}, originalTenant={}, sandboxTenant={}",
                sandboxId, currentTenantId, sandboxTenantId);
    }

    public void switchToProduction() {
        Long original = originalTenantId.get();
        if (original == null) {
            log.warn("No original tenant ID found, cannot switch back to production");
            throw new ValidationException("Not currently in sandbox mode");
        }

        TenantContext.setTenantId(original);
        originalTenantId.remove();

        log.info("Switched back to production: tenantId={}", original);
    }

    public SandboxPromotion promoteSandbox(Long sandboxId, Long targetTenantId, String promotionType,
                                           List<Long> entityIds, List<String> entityNames) {
        Sandbox sandbox = findEntity(sandboxId);
        Long tenantId = TenantContext.getTenantIdOrDefault();

        SandboxPromotion promotion = SandboxPromotion.builder()
                .tenantId(tenantId)
                .sandboxId(sandboxId)
                .targetTenantId(targetTenantId)
                .promotionType(com.platform.model.entity.enterprise.PromotionType.valueOf(promotionType))
                .entitiesPromoted(entityNames != null ? entityNames.toArray(new String[0]) : null)
                .promotionStatus(PromotionStatus.PENDING)
                .promotedBy(SecurityUtils.getCurrentUserId())
                .startedAt(Instant.now())
                .status(StatusConstants.ACTIVE)
                .build();

        SandboxPromotion saved = promotionRepository.save(promotion);

        // Execute promotion asynchronously
        try {
            executePromotion(saved);
        } catch (Exception e) {
            promotion.setPromotionStatus(PromotionStatus.FAILED);
            promotion.setErrorMessage(e.getMessage());
            promotion.setCompletedAt(Instant.now());
            promotionRepository.save(promotion);
            log.error("Sandbox promotion failed: id={}, error={}", saved.getId(), e.getMessage(), e);
            throw new ValidationException("Promotion failed: " + e.getMessage());
        }

        return saved;
    }

    private void executePromotion(SandboxPromotion promotion) {
        promotion.setPromotionStatus(PromotionStatus.IN_PROGRESS);
        promotionRepository.save(promotion);

        Long sandboxTenantId = 9000L + promotion.getSandboxId();

        // TODO: Implement actual data promotion from sandboxTenantId to targetTenantId
        // This would involve:
        // 1. For each entity in entitiesPromoted
        // 2. Copy records from data_{entity} where tenant_id = sandboxTenantId
        // 3. Insert into data_{entity} with tenant_id = targetTenantId
        // 4. Preserve createdBy/updatedBy references

        promotion.setRecordsPromoted(0); // TODO: Set actual count
        promotion.setPromotionStatus(PromotionStatus.COMPLETED);
        promotion.setCompletedAt(Instant.now());
        promotionRepository.save(promotion);

        log.info("Sandbox promotion completed: id={}, records={}", promotion.getId(), promotion.getRecordsPromoted());
    }

    @Transactional(readOnly = true)
    public List<SandboxPromotion> getPromotionHistory(Long sandboxId) {
        return promotionRepository.findAllBySandboxIdOrderByCreatedAtDesc(sandboxId);
    }

    @Scheduled(cron = "0 0 * * * *") // Hourly
    public void checkExpiry() {
        log.info("Running sandbox expiry check...");
        List<Sandbox> expiringSandboxes = sandboxRepository.findExpiringSandboxes(Instant.now());

        for (Sandbox sandbox : expiringSandboxes) {
            sandbox.setIsActive(false);
            sandbox.setUpdatedBy(1L); // System user
            sandboxRepository.save(sandbox);
            log.warn("Expired sandbox: id={}, slug={}, expiresAt={}", sandbox.getId(), sandbox.getSandboxSlug(), sandbox.getExpiresAt());
        }

        log.info("Sandbox expiry check completed. Expired {} sandboxes.", expiringSandboxes.size());
    }

    @Scheduled(cron = "0 0 2 * * *") // Daily at 2 AM
    public void autoReset() {
        log.info("Running sandbox auto-reset check...");
        Instant threshold = Instant.now().minus(1, ChronoUnit.DAYS);
        List<Sandbox> sandboxesToReset = sandboxRepository.findSandboxesNeedingReset(threshold);

        for (Sandbox sandbox : sandboxesToReset) {
            if (sandbox.getResetIntervalDays() != null && sandbox.getResetIntervalDays() > 0) {
                Instant lastReset = sandbox.getLastResetAt();
                if (lastReset == null || lastReset.isBefore(Instant.now().minus(sandbox.getResetIntervalDays(), ChronoUnit.DAYS))) {
                    try {
                        resetSandbox(sandbox.getId());
                        log.info("Auto-reset sandbox: id={}, slug={}", sandbox.getId(), sandbox.getSandboxSlug());
                    } catch (Exception e) {
                        log.error("Failed to auto-reset sandbox: id={}, error={}", sandbox.getId(), e.getMessage(), e);
                    }
                }
            }
        }

        log.info("Sandbox auto-reset completed. Reset {} sandboxes.", sandboxesToReset.size());
    }

    public void setConfig(Long sandboxId, String key, String value) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Sandbox sandbox = findEntity(sandboxId);

        SandboxConfig config = configRepository.findBySandboxIdAndConfigKeyAndStatusNot(sandboxId, key, StatusConstants.DELETED)
                .orElse(SandboxConfig.builder()
                        .tenantId(tenantId)
                        .sandboxId(sandboxId)
                        .configKey(key)
                        .status(StatusConstants.ACTIVE)
                        .build());

        config.setConfigValue(value);
        configRepository.save(config);
        log.info("Set sandbox config: sandboxId={}, key={}", sandboxId, key);
    }

    @Transactional(readOnly = true)
    public String getConfig(Long sandboxId, String key) {
        SandboxConfig config = configRepository.findBySandboxIdAndConfigKeyAndStatusNot(sandboxId, key, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("SandboxConfig not found with key: " + key));
        return config.getConfigValue();
    }

    @Transactional(readOnly = true)
    public List<SandboxConfig> getAllConfig(Long sandboxId) {
        return configRepository.findAllBySandboxIdAndStatusNot(sandboxId, StatusConstants.DELETED);
    }

    private Sandbox findEntity(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return sandboxRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Sandbox", id));
    }
}
