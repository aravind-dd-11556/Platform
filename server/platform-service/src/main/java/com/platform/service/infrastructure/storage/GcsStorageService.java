package com.platform.service.infrastructure.storage;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.*;
import com.platform.service.document.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

/**
 * Google Cloud Storage service implementation
 * Uses Google Cloud SDK for GCS operations
 */
@Slf4j
public class GcsStorageService implements StorageService {

    private final Storage storage;
    private final String bucketName;

    /**
     * Initialize GCS client with credentials from configuration
     *
     * @param providerConfig Configuration map containing region, bucket, serviceAccountJson
     */
    public GcsStorageService(Map<String, Object> providerConfig) {
        this.bucketName = (String) providerConfig.get("bucket");
        String serviceAccountJson = (String) providerConfig.get("serviceAccountJson");

        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("GCS bucket name is required");
        }
        if (serviceAccountJson == null || serviceAccountJson.isBlank()) {
            throw new IllegalArgumentException("GCS service account JSON is required");
        }

        try {
            // Parse service account credentials from JSON string
            ServiceAccountCredentials credentials = ServiceAccountCredentials.fromStream(
                new ByteArrayInputStream(serviceAccountJson.getBytes())
            );

            this.storage = StorageOptions.newBuilder()
                .setCredentials(credentials)
                .build()
                .getService();

            log.info("Initialized GcsStorageService: bucket={}", bucketName);

        } catch (Exception e) {
            log.error("Failed to initialize GCS storage", e);
            throw new RuntimeException("Failed to initialize GCS storage", e);
        }
    }

    @Override
    public String store(MultipartFile file, String tenantFolder) throws IOException {
        // Build GCS object name: {tenantId}/{yyyy/MM/dd}/{uuid}_{sanitizedName}
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;

        String objectName = tenantFolder + "/" + datePath + "/" + uniqueName;

        try {
            BlobId blobId = BlobId.of(bucketName, objectName);
            BlobInfo blobInfo = BlobInfo.newBuilder(blobId)
                .setContentType(file.getContentType())
                .build();

            storage.create(blobInfo, file.getBytes());

            log.debug("Stored file in GCS: bucket={}, object={}", bucketName, objectName);
            return objectName;

        } catch (Exception e) {
            log.error("Failed to upload file to GCS: bucket={}, object={}", bucketName, objectName, e);
            throw new IOException("Failed to upload file to GCS", e);
        }
    }

    @Override
    public Resource load(String filePath) throws IOException {
        try {
            Blob blob = storage.get(BlobId.of(bucketName, filePath));
            if (blob == null || !blob.exists()) {
                throw new IOException("File not found in GCS: " + filePath);
            }

            byte[] data = blob.getContent();

            log.debug("Loaded file from GCS: bucket={}, object={}, size={}", bucketName, filePath, data.length);
            return new ByteArrayResource(data);

        } catch (Exception e) {
            log.error("Failed to load file from GCS: bucket={}, object={}", bucketName, filePath, e);
            throw new IOException("Failed to load file from GCS", e);
        }
    }

    @Override
    public InputStream getInputStream(String filePath) throws IOException {
        try {
            Blob blob = storage.get(BlobId.of(bucketName, filePath));
            if (blob == null || !blob.exists()) {
                throw new IOException("File not found in GCS: " + filePath);
            }

            // Use reader channel for streaming
            return Channels.newInputStream(blob.reader());

        } catch (Exception e) {
            log.error("Failed to get input stream from GCS: bucket={}, object={}", bucketName, filePath, e);
            throw new IOException("Failed to get input stream from GCS", e);
        }
    }

    @Override
    public void delete(String filePath) throws IOException {
        try {
            boolean deleted = storage.delete(BlobId.of(bucketName, filePath));

            if (deleted) {
                log.debug("Deleted file from GCS: bucket={}, object={}", bucketName, filePath);
            } else {
                log.warn("File not found for deletion in GCS: bucket={}, object={}", bucketName, filePath);
            }

        } catch (Exception e) {
            log.error("Failed to delete file from GCS: bucket={}, object={}", bucketName, filePath, e);
            throw new IOException("Failed to delete file from GCS", e);
        }
    }

    @Override
    public boolean exists(String filePath) {
        try {
            Blob blob = storage.get(BlobId.of(bucketName, filePath));
            return blob != null && blob.exists();

        } catch (Exception e) {
            log.error("Failed to check file existence in GCS: bucket={}, object={}", bucketName, filePath, e);
            return false;
        }
    }

    @Override
    public String getProviderType() {
        return "GCP_GCS";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "unnamed";
        }
        // Remove dangerous characters
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
