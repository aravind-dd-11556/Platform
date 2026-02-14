package com.platform.service.infrastructure;

import com.platform.common.context.TenantContext;
import com.platform.common.exception.PlatformException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.infrastructure.InfrastructureConfigRequest;
import com.platform.model.dto.infrastructure.InfrastructureConfigResponse;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.repository.infrastructure.TenantInfrastructureConfigRepository;
import com.platform.security.encryption.CredentialEncryptionService;
import com.platform.service.enterprise.LicenseFeatureService;
import com.platform.service.infrastructure.cache.CacheServiceFactory;
import com.platform.service.infrastructure.database.DatabaseConnectionFactory;
import com.platform.service.infrastructure.messaging.MessagingServiceFactory;
import com.platform.service.infrastructure.storage.StorageServiceFactory;
import com.platform.service.notification.email.EmailServiceFactory;
import com.platform.service.notification.sms.SmsServiceFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for managing multi-cloud infrastructure configurations
 * Handles license validation, credential encryption, and cache invalidation
 */
@Service
@Slf4j
public class InfrastructureConfigService {

    private final TenantInfrastructureConfigRepository configRepository;
    private final CredentialEncryptionService encryptionService;
    private final LicenseFeatureService licenseFeatureService;
    private final StorageServiceFactory storageServiceFactory;
    private final CacheServiceFactory cacheServiceFactory;
    private final MessagingServiceFactory messagingServiceFactory;
    private final DatabaseConnectionFactory databaseConnectionFactory;
    private final EmailServiceFactory emailServiceFactory;
    private final SmsServiceFactory smsServiceFactory;

    public InfrastructureConfigService(TenantInfrastructureConfigRepository configRepository,
                                       CredentialEncryptionService encryptionService,
                                       LicenseFeatureService licenseFeatureService,
                                       @Lazy StorageServiceFactory storageServiceFactory,
                                       @Lazy CacheServiceFactory cacheServiceFactory,
                                       @Lazy MessagingServiceFactory messagingServiceFactory,
                                       @Lazy DatabaseConnectionFactory databaseConnectionFactory,
                                       @Lazy EmailServiceFactory emailServiceFactory,
                                       @Lazy SmsServiceFactory smsServiceFactory) {
        this.configRepository = configRepository;
        this.encryptionService = encryptionService;
        this.licenseFeatureService = licenseFeatureService;
        this.storageServiceFactory = storageServiceFactory;
        this.cacheServiceFactory = cacheServiceFactory;
        this.messagingServiceFactory = messagingServiceFactory;
        this.databaseConnectionFactory = databaseConnectionFactory;
        this.emailServiceFactory = emailServiceFactory;
        this.smsServiceFactory = smsServiceFactory;
    }

    // Credential field names that need encryption
    private static final Set<String> CREDENTIAL_FIELDS = Set.of(
        "accessKeyId", "secretAccessKey", "accessKey",
        "serviceAccountJson", "apiToken", "apiKey",
        "connectionString", "password"
    );

    // Sensitive fields to mask in responses
    private static final Set<String> SENSITIVE_FIELDS = Set.of(
        "accessKeyId", "secretAccessKey", "accessKey",
        "serviceAccountJson", "apiToken", "apiKey",
        "connectionString", "password", "token"
    );

    /**
     * Create new infrastructure configuration
     */
    @Transactional
    public InfrastructureConfigResponse createConfig(InfrastructureConfigRequest request) {
        Long tenantId = TenantContext.getTenantId();
        log.info("Creating infrastructure config for tenant {}: layer={}, provider={}",
            tenantId, request.getInfrastructureLayer(), request.getProviderType());

        // Validate license for cloud providers
        validateLicenseForProvider(request.getInfrastructureLayer(), request.getProviderType());

        // Encrypt credentials in provider config
        Map<String, Object> encryptedConfig = encryptCredentialsInConfig(
            request.getProviderConfig(),
            tenantId
        );

        // Create entity
        TenantInfrastructureConfig config = new TenantInfrastructureConfig();
        config.setTenantId(tenantId);
        config.setInfrastructureLayer(request.getInfrastructureLayer());
        config.setProviderType(request.getProviderType());
        config.setProviderConfig(encryptedConfig);
        config.setIsActive(request.getIsActive());
        config.setIsDefault(request.getIsDefault());
        config.setStatus("ACTIVE");
        config.setCreatedBy(TenantContext.getUserId());

        // If setting as default, unset previous defaults
        if (Boolean.TRUE.equals(request.getIsDefault())) {
            configRepository.unsetDefaultsForLayer(tenantId, request.getInfrastructureLayer());
        }

        config = configRepository.save(config);

        log.info("Created infrastructure config {} for tenant {}", config.getId(), tenantId);

        return mapToResponse(config);
    }

    /**
     * Get all configurations for current tenant
     */
    @Transactional(readOnly = true)
    public List<InfrastructureConfigResponse> listAll() {
        Long tenantId = TenantContext.getTenantId();
        List<TenantInfrastructureConfig> configs = configRepository.findByTenantIdAndStatusNot(
            tenantId,
            "DELETED"
        );
        return configs.stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    /**
     * Get configurations by layer
     */
    @Transactional(readOnly = true)
    public List<InfrastructureConfigResponse> listByLayer(InfrastructureLayer layer) {
        Long tenantId = TenantContext.getTenantId();
        List<TenantInfrastructureConfig> configs = configRepository
            .findByTenantIdAndInfrastructureLayerAndStatusNot(tenantId, layer, "DELETED");
        return configs.stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    /**
     * Get configuration by ID
     */
    @Transactional(readOnly = true)
    public InfrastructureConfigResponse getById(Long id) {
        Long tenantId = TenantContext.getTenantId();
        TenantInfrastructureConfig config = configRepository
            .findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Infrastructure configuration not found: " + id));
        return mapToResponse(config);
    }

    /**
     * Get default configuration for a layer (used by factories)
     * Returns decrypted credentials for internal use
     */
    @Transactional(readOnly = true)
    public TenantInfrastructureConfig getDefaultConfig(Long tenantId, InfrastructureLayer layer) {
        Optional<TenantInfrastructureConfig> config = configRepository
            .findByTenantIdAndInfrastructureLayerAndIsDefaultTrueAndStatusNot(
                tenantId,
                layer,
                "DELETED"
            );

        if (config.isEmpty()) {
            log.debug("No default {} config for tenant {}, falling back to ON_PREMISE", layer, tenantId);
            // Fallback to on-premise if no default configured
            config = configRepository.findByTenantIdAndInfrastructureLayerAndProviderTypeAndIsActiveTrueAndStatusNot(
                tenantId,
                layer,
                ProviderType.ON_PREMISE,
                "DELETED"
            );
        }

        if (config.isEmpty()) {
            throw new PlatformException(
                "No infrastructure configuration found for tenant " + tenantId + " and layer " + layer
            );
        }

        TenantInfrastructureConfig result = config.get();

        // Decrypt credentials for internal use
        result.setProviderConfig(decryptCredentialsInConfig(result.getProviderConfig(), tenantId));

        return result;
    }

    /**
     * Update configuration
     */
    @Transactional
    public InfrastructureConfigResponse update(Long id, InfrastructureConfigRequest request) {
        Long tenantId = TenantContext.getTenantId();
        log.info("Updating infrastructure config {} for tenant {}", id, tenantId);

        TenantInfrastructureConfig config = configRepository
            .findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Infrastructure configuration not found: " + id));

        // Validate license if provider changed
        if (request.getProviderType() != config.getProviderType()) {
            validateLicenseForProvider(request.getInfrastructureLayer(), request.getProviderType());
        }

        // Encrypt credentials
        Map<String, Object> encryptedConfig = encryptCredentialsInConfig(
            request.getProviderConfig(),
            tenantId
        );

        // Update fields
        config.setProviderType(request.getProviderType());
        config.setProviderConfig(encryptedConfig);
        config.setIsActive(request.getIsActive());
        config.setUpdatedBy(TenantContext.getUserId());

        // Handle default flag
        if (Boolean.TRUE.equals(request.getIsDefault()) && !Boolean.TRUE.equals(config.getIsDefault())) {
            configRepository.unsetDefaultsForLayer(tenantId, config.getInfrastructureLayer());
            config.setIsDefault(true);
        }

        config = configRepository.save(config);

        // Invalidate factory caches for the affected layer
        invalidateLayerCache(config.getInfrastructureLayer(), tenantId);

        log.info("Updated infrastructure config {} for tenant {}", id, tenantId);

        return mapToResponse(config);
    }

    /**
     * Delete configuration (soft delete)
     */
    @Transactional
    public void delete(Long id) {
        Long tenantId = TenantContext.getTenantId();
        log.info("Deleting infrastructure config {} for tenant {}", id, tenantId);

        TenantInfrastructureConfig config = configRepository
            .findByIdAndTenantIdAndStatusNot(id, tenantId, "DELETED")
            .orElseThrow(() -> new PlatformException("Infrastructure configuration not found: " + id));

        // Prevent deletion of last config for a layer
        Long activeCount = configRepository.countByTenantIdAndInfrastructureLayerAndIsActiveTrueAndStatusNot(
            tenantId,
            config.getInfrastructureLayer(),
            "DELETED"
        );

        if (activeCount <= 1) {
            throw new ValidationException(
                "Cannot delete last active configuration for " + config.getInfrastructureLayer()
            );
        }

        config.setStatus("DELETED");
        config.setIsActive(false);
        config.setUpdatedBy(TenantContext.getUserId());
        configRepository.save(config);

        // Invalidate factory caches for the affected layer
        invalidateLayerCache(config.getInfrastructureLayer(), tenantId);

        log.info("Deleted infrastructure config {} for tenant {}", id, tenantId);
    }

    /**
     * Invalidate factory caches when infrastructure configuration changes
     */
    private void invalidateLayerCache(InfrastructureLayer layer, Long tenantId) {
        switch (layer) {
            case STORAGE -> {
                storageServiceFactory.invalidateCache(tenantId);
                log.debug("Invalidated storage service cache for tenant {}", tenantId);
            }
            case CACHING -> {
                cacheServiceFactory.invalidateCache(tenantId);
                log.debug("Invalidated cache service cache for tenant {}", tenantId);
            }
            case MESSAGING -> {
                messagingServiceFactory.invalidateCache(tenantId);
                log.debug("Invalidated messaging service cache for tenant {}", tenantId);
            }
            case DATABASE -> {
                databaseConnectionFactory.invalidateCache(tenantId);
                log.debug("Invalidated database connection cache for tenant {}", tenantId);
            }
            case EMAIL -> {
                emailServiceFactory.invalidateCache(tenantId);
                log.debug("Invalidated email service cache for tenant {}", tenantId);
            }
            case SMS -> {
                smsServiceFactory.invalidateCache(tenantId);
                log.debug("Invalidated SMS service cache for tenant {}", tenantId);
            }
        }
    }

    /**
     * Validate license feature for cloud provider
     */
    private void validateLicenseForProvider(InfrastructureLayer layer, ProviderType provider) {
        // ON_PREMISE is always allowed
        if (provider == ProviderType.ON_PREMISE) {
            return;
        }

        // Build feature code (e.g., CLOUD_STORAGE_AWS)
        String featureCode = "CLOUD_" + layer.name() + "_" + provider.name();

        if (!licenseFeatureService.checkFeature(featureCode)) {
            throw new ValidationException(
                "License does not include " + provider.name() + " " + layer.name() + " support. " +
                    "Feature required: " + featureCode
            );
        }
    }

    /**
     * Encrypt credential fields in provider config
     */
    private Map<String, Object> encryptCredentialsInConfig(Map<String, Object> config, Long tenantId) {
        Map<String, Object> result = new HashMap<>(config);

        for (String credentialField : CREDENTIAL_FIELDS) {
            if (result.containsKey(credentialField)) {
                Object value = result.get(credentialField);
                if (value instanceof String plaintext && !plaintext.isBlank()) {
                    // Encrypt the credential
                    CredentialEncryptionService.EncryptedCredential encrypted =
                        encryptionService.encrypt(plaintext, tenantId);

                    // Store as nested map with encryption metadata
                    Map<String, Object> encryptedData = new HashMap<>();
                    encryptedData.put("encrypted", true);
                    encryptedData.put("value", encrypted.getEncryptedValue());
                    encryptedData.put("iv", encrypted.getIv());
                    encryptedData.put("keyVersion", encrypted.getKeyVersion());

                    result.put(credentialField, encryptedData);
                }
            }
        }

        return result;
    }

    /**
     * Decrypt credential fields in provider config (for internal use only)
     */
    private Map<String, Object> decryptCredentialsInConfig(Map<String, Object> config, Long tenantId) {
        Map<String, Object> result = new HashMap<>(config);

        for (String credentialField : CREDENTIAL_FIELDS) {
            if (result.containsKey(credentialField)) {
                Object value = result.get(credentialField);
                if (value instanceof Map encryptedData) {
                    Boolean isEncrypted = (Boolean) encryptedData.get("encrypted");
                    if (Boolean.TRUE.equals(isEncrypted)) {
                        String encryptedValue = (String) encryptedData.get("value");
                        String iv = (String) encryptedData.get("iv");
                        Integer keyVersion = (Integer) encryptedData.get("keyVersion");

                        // Decrypt the credential
                        String plaintext = encryptionService.decrypt(
                            encryptedValue,
                            iv,
                            tenantId,
                            keyVersion != null ? keyVersion : 1
                        );

                        result.put(credentialField, plaintext);
                    }
                }
            }
        }

        return result;
    }

    /**
     * Map entity to response DTO with masked credentials
     */
    private InfrastructureConfigResponse mapToResponse(TenantInfrastructureConfig config) {
        // Mask sensitive fields in config
        Map<String, Object> maskedConfig = new HashMap<>(config.getProviderConfig());
        for (String sensitiveField : SENSITIVE_FIELDS) {
            if (maskedConfig.containsKey(sensitiveField)) {
                maskedConfig.put(sensitiveField, "***MASKED***");
            }
        }

        return InfrastructureConfigResponse.builder()
            .id(config.getId())
            .tenantId(config.getTenantId())
            .infrastructureLayer(config.getInfrastructureLayer())
            .providerType(config.getProviderType())
            .providerConfig(maskedConfig)
            .isActive(config.getIsActive())
            .isDefault(config.getIsDefault())
            .status(config.getStatus())
            .createdAt(config.getCreatedAt())
            .updatedAt(config.getUpdatedAt())
            .createdBy(config.getCreatedBy())
            .updatedBy(config.getUpdatedBy())
            .build();
    }
}
