package com.platform.service.infrastructure.storage;

import com.platform.common.context.TenantContext;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.service.document.LocalFileStorageService;
import com.platform.service.document.StorageService;
import com.platform.service.infrastructure.InfrastructureConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for StorageServiceFactory
 * Tests provider selection, caching, and invalidation
 */
@ExtendWith(MockitoExtension.class)
class StorageServiceFactoryTest {

    @Mock
    private InfrastructureConfigService configService;

    @Mock
    private LocalFileStorageService localFileStorageService;

    private StorageServiceFactory factory;

    private static final Long TENANT_ID = 1L;

    @BeforeEach
    void setUp() {
        factory = new StorageServiceFactory(configService, localFileStorageService);
        TenantContext.setTenantId(TENANT_ID);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void testGetStorageService_OnPremise_ReturnsLocalService() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenReturn(config);

        // When
        StorageService result = factory.getStorageService(TENANT_ID);

        // Then
        assertSame(localFileStorageService, result);
        verify(configService).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testGetStorageService_AWS_ReturnsS3Service() {
        // Given
        Map<String, Object> awsConfig = new HashMap<>();
        awsConfig.put("region", "us-east-1");
        awsConfig.put("bucket", "test-bucket");
        awsConfig.put("accessKeyId", "TEST_KEY");
        awsConfig.put("secretAccessKey", "TEST_SECRET");

        TenantInfrastructureConfig config = createConfig(ProviderType.AWS);
        config.setProviderConfig(awsConfig);

        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenReturn(config);

        // When
        StorageService result = factory.getStorageService(TENANT_ID);

        // Then
        assertNotNull(result);
        assertEquals("AWS_S3", result.getProviderType());
        verify(configService).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testGetStorageService_UsesCache_OnSecondCall() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenReturn(config);

        // When - call twice
        StorageService first = factory.getStorageService(TENANT_ID);
        StorageService second = factory.getStorageService(TENANT_ID);

        // Then - should return same instance and only call config service once
        assertSame(first, second);
        verify(configService, times(1)).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testInvalidateCache_ForcesNewServiceCreation() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenReturn(config);

        // When
        StorageService first = factory.getStorageService(TENANT_ID);
        factory.invalidateCache(TENANT_ID);
        StorageService second = factory.getStorageService(TENANT_ID);

        // Then - should call config service twice (cache was invalidated)
        verify(configService, times(2)).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testInvalidateAll_ClearsAllTenantCaches() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(any(), eq(InfrastructureLayer.STORAGE)))
            .thenReturn(config);

        // When - create cache entries for multiple tenants
        factory.getStorageService(1L);
        factory.getStorageService(2L);
        factory.invalidateAll();
        factory.getStorageService(1L);
        factory.getStorageService(2L);

        // Then - should call config service 4 times (2 initial + 2 after invalidate)
        verify(configService, times(4)).getDefaultConfig(any(), eq(InfrastructureLayer.STORAGE));
    }

    @Test
    void testGetStorageService_FromContext_UsesTenantContext() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenReturn(config);

        // When
        StorageService result = factory.getStorageService();

        // Then
        assertSame(localFileStorageService, result);
        verify(configService).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testGetStorageService_FallsBackToLocal_OnError() {
        // Given - config service throws exception
        when(configService.getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE))
            .thenThrow(new RuntimeException("Config not found"));

        // When
        StorageService result = factory.getStorageService(TENANT_ID);

        // Then - should fallback to local storage
        assertSame(localFileStorageService, result);
        verify(configService).getDefaultConfig(TENANT_ID, InfrastructureLayer.STORAGE);
    }

    @Test
    void testGetStorageService_DifferentTenants_UseSeparateCaches() {
        // Given
        TenantInfrastructureConfig config = createConfig(ProviderType.ON_PREMISE);
        when(configService.getDefaultConfig(any(), eq(InfrastructureLayer.STORAGE)))
            .thenReturn(config);

        // When
        StorageService tenant1 = factory.getStorageService(1L);
        StorageService tenant2 = factory.getStorageService(2L);

        // Then - each tenant gets their own service instance
        verify(configService, times(2)).getDefaultConfig(any(), eq(InfrastructureLayer.STORAGE));
    }

    // Helper method to create test configurations
    private TenantInfrastructureConfig createConfig(ProviderType providerType) {
        TenantInfrastructureConfig config = new TenantInfrastructureConfig();
        config.setId(1L);
        config.setTenantId(TENANT_ID);
        config.setInfrastructureLayer(InfrastructureLayer.STORAGE);
        config.setProviderType(providerType);
        config.setProviderConfig(new HashMap<>());
        config.setIsActive(true);
        config.setIsDefault(true);
        return config;
    }
}
