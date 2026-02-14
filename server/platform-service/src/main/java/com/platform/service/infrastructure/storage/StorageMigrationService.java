package com.platform.service.infrastructure.storage;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.PlatformException;
import com.platform.model.entity.AuxFile;
import com.platform.model.entity.infrastructure.InfrastructureLayer;
import com.platform.model.entity.infrastructure.ProviderType;
import com.platform.model.entity.infrastructure.TenantInfrastructureConfig;
import com.platform.repository.document.AuxFileRepository;
import com.platform.service.document.StorageService;
import com.platform.service.infrastructure.InfrastructureConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Service for migrating files between storage providers
 * Supports migrating from LOCAL to S3/GCS/Azure and vice versa
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StorageMigrationService {

    private final AuxFileRepository fileRepository;
    private final InfrastructureConfigService infrastructureConfigService;
    private final StorageServiceFactory storageServiceFactory;

    /**
     * Migrate all files for a tenant from current storage to a new provider
     * Runs asynchronously to avoid blocking the request thread
     *
     * @param tenantId Tenant ID
     * @param targetProviderId Target infrastructure config ID
     * @return Migration job ID (can be used to track progress)
     */
    @Async
    @Transactional
    public String migrateAllFiles(Long tenantId, Long targetProviderId) {
        log.info("Starting file migration for tenant {} to provider config {}", tenantId, targetProviderId);

        // Set tenant context for async execution
        TenantContext.setTenantId(tenantId);
        TenantContext.setSystemExecution(true);

        try {
            // Get target configuration
            TenantInfrastructureConfig targetConfig = infrastructureConfigService
                .getDefaultConfig(tenantId, InfrastructureLayer.STORAGE);

            // Get source storage service (current)
            StorageService sourceStorage = storageServiceFactory.getStorageService(tenantId);
            String sourceProvider = sourceStorage.getProviderType();

            // Create target storage service based on target config
            StorageService targetStorage = createStorageServiceFromConfig(targetConfig);
            String targetProvider = targetStorage.getProviderType();

            log.info("Migrating files from {} to {} for tenant {}", sourceProvider, targetProvider, tenantId);

            // Get all active files for tenant
            List<AuxFile> files = fileRepository.findAllByTenantIdAndIsLatestAndStatusNot(
                tenantId,
                true,
                StatusConstants.DELETED
            );

            int totalFiles = files.size();
            int successCount = 0;
            int failedCount = 0;

            log.info("Found {} files to migrate for tenant {}", totalFiles, tenantId);

            for (AuxFile file : files) {
                try {
                    migrateFile(file, sourceStorage, targetStorage, targetProvider);
                    successCount++;

                    if (successCount % 10 == 0) {
                        log.info("Migration progress: {}/{} files migrated", successCount, totalFiles);
                    }

                } catch (Exception e) {
                    failedCount++;
                    log.error("Failed to migrate file {}: {}", file.getId(), e.getMessage(), e);
                }
            }

            // Invalidate cache after migration
            storageServiceFactory.invalidateCache(tenantId);

            log.info("Migration completed for tenant {}: {} succeeded, {} failed out of {} total",
                tenantId, successCount, failedCount, totalFiles);

            return "MIGRATION_" + tenantId + "_" + System.currentTimeMillis();

        } catch (Exception e) {
            log.error("Migration failed for tenant {}", tenantId, e);
            throw new PlatformException("File migration failed: " + e.getMessage());
        } finally {
            TenantContext.clear();
        }
    }

    /**
     * Migrate a single file from source to target storage
     */
    @Transactional
    public void migrateFile(AuxFile file, StorageService sourceStorage, StorageService targetStorage,
                           String targetProvider) throws IOException {

        log.debug("Migrating file {} from {} to {}", file.getId(), file.getStorageType(), targetProvider);

        // Download file from source
        try (InputStream inputStream = sourceStorage.getInputStream(file.getFilePath())) {

            // Create a mock MultipartFile for upload to target
            byte[] fileData = inputStream.readAllBytes();
            MultipartFile multipartFile = new InMemoryMultipartFile(
                file.getFileName(),
                file.getFileName(),
                file.getMimeType(),
                fileData
            );

            // Upload to target storage
            String newPath = targetStorage.store(multipartFile, String.valueOf(file.getTenantId()));

            // Update file record with new path and storage type
            String oldPath = file.getFilePath();
            file.setFilePath(newPath);
            file.setStorageType(targetProvider);
            fileRepository.save(file);

            log.debug("Migrated file {}: {} -> {} ({})", file.getId(), oldPath, newPath, targetProvider);

            // Optional: Delete from source storage (commented out for safety)
            // sourceStorage.delete(oldPath);
        }
    }

    /**
     * Create storage service from configuration
     */
    private StorageService createStorageServiceFromConfig(TenantInfrastructureConfig config) {
        ProviderType provider = config.getProviderType();

        return switch (provider) {
            case AWS -> new S3StorageService(config.getProviderConfig());
            case GCP -> new GcsStorageService(config.getProviderConfig());
            case AZURE -> new AzureBlobStorageService(config.getProviderConfig());
            case ON_PREMISE -> storageServiceFactory.getStorageService(config.getTenantId());
        };
    }

    /**
     * In-memory implementation of MultipartFile for migration purposes
     */
    private static class InMemoryMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        public InMemoryMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return content.length == 0;
        }

        @Override
        public long getSize() {
            return content.length;
        }

        @Override
        public byte[] getBytes() {
            return content;
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException, IllegalStateException {
            throw new UnsupportedOperationException("transferTo not supported for in-memory file");
        }
    }
}
