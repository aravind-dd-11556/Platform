package com.platform.service.infrastructure;

import com.platform.common.context.TenantContext;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for InfrastructureConfigService
 * Tests configuration CRUD, license validation, and credential encryption
 */
@ExtendWith(MockitoExtension.class)
class InfrastructureConfigServiceTest {

    @Mock
    private TenantInfrastructureConfigRepository configRepository;

    @Mock
    private CredentialEncryptionService encryptionService;

    @Mock
    private LicenseFeatureService licenseFeatureService;

    @Mock
    private StorageServiceFactory storageServiceFactory;

    @Mock
    private CacheServiceFactory cacheServiceFactory;

    @Mock
    private MessagingServiceFactory messagingServiceFactory;

    @Mock
    private DatabaseConnectionFactory databaseConnectionFactory;

    @Mock
    private com.platform.service.notification.email.EmailServiceFactory emailServiceFactory;

    @Mock
    private com.platform.service.notification.sms.SmsServiceFactory smsServiceFactory;

    private InfrastructureConfigService service;

    private static final Long TENANT_ID = 1L;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        service = new InfrastructureConfigService(
            configRepository,
            encryptionService,
            licenseFeatureService,
            storageServiceFactory,
            cacheServiceFactory,
            messagingServiceFactory,
            databaseConnectionFactory,
            emailServiceFactory,
            smsServiceFactory
        );
        TenantContext.setTenantId(TENANT_ID);
        TenantContext.setUserId(USER_ID);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void testCreateConfig_OnPremise_NoLicenseCheck() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.ON_PREMISE);

        TenantInfrastructureConfig savedConfig = new TenantInfrastructureConfig();
        savedConfig.setId(1L);
        savedConfig.setTenantId(TENANT_ID);
        savedConfig.setInfrastructureLayer(InfrastructureLayer.STORAGE);
        savedConfig.setProviderType(ProviderType.ON_PREMISE);
        savedConfig.setProviderConfig(request.getProviderConfig());

        when(configRepository.save(any())).thenReturn(savedConfig);

        // When
        InfrastructureConfigResponse response = service.createConfig(request);

        // Then
        assertNotNull(response);
        assertEquals(ProviderType.ON_PREMISE, response.getProviderType());
        verify(licenseFeatureService, never()).checkFeature(anyString());
        verify(configRepository).save(any(TenantInfrastructureConfig.class));
    }

    @Test
    void testCreateConfig_AWS_RequiresLicense() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);
        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(true);
        when(encryptionService.encrypt(anyString(), eq(TENANT_ID)))
            .thenReturn(new CredentialEncryptionService.EncryptedCredential("encrypted", "iv", 1));

        TenantInfrastructureConfig savedConfig = new TenantInfrastructureConfig();
        savedConfig.setId(1L);
        savedConfig.setProviderType(ProviderType.AWS);
        savedConfig.setProviderConfig(new HashMap<>());
        when(configRepository.save(any())).thenReturn(savedConfig);

        // When
        InfrastructureConfigResponse response = service.createConfig(request);

        // Then
        assertNotNull(response);
        verify(licenseFeatureService).checkFeature("CLOUD_STORAGE_AWS");
        verify(encryptionService, atLeastOnce()).encrypt(anyString(), eq(TENANT_ID));
    }

    @Test
    void testCreateConfig_AWS_LicenseNotAvailable_ThrowsException() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);
        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(false);

        // When/Then
        assertThrows(ValidationException.class, () -> service.createConfig(request));
        verify(licenseFeatureService).checkFeature("CLOUD_STORAGE_AWS");
        verify(configRepository, never()).save(any());
    }

    @Test
    void testCreateConfig_EncryptsCredentials() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);
        Map<String, Object> config = new HashMap<>();
        config.put("region", "us-east-1");
        config.put("bucket", "test-bucket");
        config.put("accessKeyId", "PLAIN_KEY");
        config.put("secretAccessKey", "PLAIN_SECRET");
        request.setProviderConfig(config);

        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(true);
        when(encryptionService.encrypt(anyString(), eq(TENANT_ID)))
            .thenReturn(new CredentialEncryptionService.EncryptedCredential("encrypted", "iv", 1));

        TenantInfrastructureConfig savedConfig = new TenantInfrastructureConfig();
        savedConfig.setId(1L);
        savedConfig.setProviderConfig(new HashMap<>());
        when(configRepository.save(any())).thenReturn(savedConfig);

        // When
        service.createConfig(request);

        // Then - credentials should be encrypted
        ArgumentCaptor<TenantInfrastructureConfig> captor =
            ArgumentCaptor.forClass(TenantInfrastructureConfig.class);
        verify(configRepository).save(captor.capture());

        Map<String, Object> savedProviderConfig = captor.getValue().getProviderConfig();
        assertTrue(savedProviderConfig.get("accessKeyId") instanceof Map);
        assertTrue(savedProviderConfig.get("secretAccessKey") instanceof Map);

        @SuppressWarnings("unchecked")
        Map<String, Object> encryptedKey = (Map<String, Object>) savedProviderConfig.get("accessKeyId");
        assertEquals(true, encryptedKey.get("encrypted"));
        assertNotNull(encryptedKey.get("value"));
        assertNotNull(encryptedKey.get("iv"));
    }

    @Test
    void testCreateConfig_ResponseMasksCredentials() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);
        Map<String, Object> config = new HashMap<>();
        config.put("region", "us-east-1");
        config.put("bucket", "test-bucket");
        config.put("accessKeyId", "PLAIN_KEY");
        config.put("secretAccessKey", "PLAIN_SECRET");
        request.setProviderConfig(config);

        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(true);
        when(encryptionService.encrypt(anyString(), eq(TENANT_ID)))
            .thenReturn(new CredentialEncryptionService.EncryptedCredential("encrypted", "iv", 1));

        TenantInfrastructureConfig savedConfig = new TenantInfrastructureConfig();
        savedConfig.setId(1L);
        savedConfig.setProviderConfig(config);
        when(configRepository.save(any())).thenReturn(savedConfig);

        // When
        InfrastructureConfigResponse response = service.createConfig(request);

        // Then - credentials should be masked in response
        assertEquals("***MASKED***", response.getProviderConfig().get("accessKeyId"));
        assertEquals("***MASKED***", response.getProviderConfig().get("secretAccessKey"));
        assertEquals("us-east-1", response.getProviderConfig().get("region"));
        assertEquals("test-bucket", response.getProviderConfig().get("bucket"));
    }

    @Test
    void testCreateConfig_SetAsDefault_UnsetsOthers() {
        // Given
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);
        request.setIsDefault(true);

        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(true);
        when(encryptionService.encrypt(anyString(), eq(TENANT_ID)))
            .thenReturn(new CredentialEncryptionService.EncryptedCredential("encrypted", "iv", 1));

        TenantInfrastructureConfig savedConfig = new TenantInfrastructureConfig();
        savedConfig.setId(1L);
        savedConfig.setProviderConfig(new HashMap<>());
        when(configRepository.save(any())).thenReturn(savedConfig);

        // When
        service.createConfig(request);

        // Then - should unset previous defaults
        verify(configRepository).unsetDefaultsForLayer(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testUpdate_InvalidatesCache_ForStorage() {
        // Given
        Long configId = 1L;
        InfrastructureConfigRequest request = createRequest(ProviderType.AWS);

        TenantInfrastructureConfig existingConfig = new TenantInfrastructureConfig();
        existingConfig.setId(configId);
        existingConfig.setTenantId(TENANT_ID);
        existingConfig.setInfrastructureLayer(InfrastructureLayer.STORAGE);
        existingConfig.setProviderType(ProviderType.ON_PREMISE);

        when(configRepository.findByIdAndTenantIdAndStatusNot(configId, TENANT_ID, "DELETED"))
            .thenReturn(java.util.Optional.of(existingConfig));
        when(licenseFeatureService.checkFeature("CLOUD_STORAGE_AWS")).thenReturn(true);
        when(encryptionService.encrypt(anyString(), eq(TENANT_ID)))
            .thenReturn(new CredentialEncryptionService.EncryptedCredential("encrypted", "iv", 1));
        when(configRepository.save(any())).thenReturn(existingConfig);

        // When
        service.update(configId, request);

        // Then - cache should be invalidated
        verify(storageServiceFactory).invalidateCache(TENANT_ID);
    }

    // Helper methods
    private InfrastructureConfigRequest createRequest(ProviderType providerType) {
        InfrastructureConfigRequest request = new InfrastructureConfigRequest();
        request.setInfrastructureLayer(InfrastructureLayer.STORAGE);
        request.setProviderType(providerType);

        Map<String, Object> config = new HashMap<>();
        if (providerType == ProviderType.ON_PREMISE) {
            config.put("basePath", "./data/files");
        } else if (providerType == ProviderType.AWS) {
            config.put("region", "us-east-1");
            config.put("bucket", "test-bucket");
            config.put("accessKeyId", "TEST_KEY");
            config.put("secretAccessKey", "TEST_SECRET");
        }
        request.setProviderConfig(config);
        request.setIsActive(true);
        request.setIsDefault(false);

        return request;
    }
}
