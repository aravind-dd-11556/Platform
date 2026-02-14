package com.platform.service.infrastructure.storage;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.platform.service.document.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

/**
 * Azure Blob Storage service implementation
 * Uses Azure SDK for Blob Storage operations
 */
@Slf4j
public class AzureBlobStorageService implements StorageService {

    private final BlobContainerClient containerClient;
    private final String containerName;

    /**
     * Initialize Azure Blob Storage client with credentials from configuration
     *
     * @param providerConfig Configuration map containing storageAccount, container, accessKey
     */
    public AzureBlobStorageService(Map<String, Object> providerConfig) {
        String storageAccount = (String) providerConfig.get("storageAccount");
        this.containerName = (String) providerConfig.get("container");
        String accessKey = (String) providerConfig.get("accessKey");

        if (storageAccount == null || storageAccount.isBlank()) {
            throw new IllegalArgumentException("Azure storage account name is required");
        }
        if (containerName == null || containerName.isBlank()) {
            throw new IllegalArgumentException("Azure container name is required");
        }
        if (accessKey == null || accessKey.isBlank()) {
            throw new IllegalArgumentException("Azure access key is required");
        }

        try {
            // Build connection endpoint
            String endpoint = String.format("https://%s.blob.core.windows.net", storageAccount);

            // Create credential
            StorageSharedKeyCredential credential = new StorageSharedKeyCredential(storageAccount, accessKey);

            // Create blob service client
            BlobServiceClient blobServiceClient = new BlobServiceClientBuilder()
                .endpoint(endpoint)
                .credential(credential)
                .buildClient();

            // Get container client
            this.containerClient = blobServiceClient.getBlobContainerClient(containerName);

            // Create container if it doesn't exist
            if (!containerClient.exists()) {
                containerClient.create();
                log.info("Created Azure blob container: {}", containerName);
            }

            log.info("Initialized AzureBlobStorageService: account={}, container={}", storageAccount, containerName);

        } catch (Exception e) {
            log.error("Failed to initialize Azure Blob Storage", e);
            throw new RuntimeException("Failed to initialize Azure Blob Storage", e);
        }
    }

    @Override
    public String store(MultipartFile file, String tenantFolder) throws IOException {
        // Build blob name: {tenantId}/{yyyy/MM/dd}/{uuid}_{sanitizedName}
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;

        String blobName = tenantFolder + "/" + datePath + "/" + uniqueName;

        try {
            BlobClient blobClient = containerClient.getBlobClient(blobName);

            // Upload file
            blobClient.upload(file.getInputStream(), file.getSize(), true);

            log.debug("Stored file in Azure Blob Storage: container={}, blob={}", containerName, blobName);
            return blobName;

        } catch (Exception e) {
            log.error("Failed to upload file to Azure: container={}, blob={}", containerName, blobName, e);
            throw new IOException("Failed to upload file to Azure Blob Storage", e);
        }
    }

    @Override
    public Resource load(String filePath) throws IOException {
        try {
            BlobClient blobClient = containerClient.getBlobClient(filePath);

            if (!blobClient.exists()) {
                throw new IOException("File not found in Azure Blob Storage: " + filePath);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            blobClient.downloadStream(outputStream);
            byte[] data = outputStream.toByteArray();

            log.debug("Loaded file from Azure: container={}, blob={}, size={}", containerName, filePath, data.length);
            return new ByteArrayResource(data);

        } catch (BlobStorageException e) {
            if (e.getStatusCode() == 404) {
                throw new IOException("File not found in Azure Blob Storage: " + filePath, e);
            }
            log.error("Failed to load file from Azure: container={}, blob={}", containerName, filePath, e);
            throw new IOException("Failed to load file from Azure Blob Storage", e);
        } catch (Exception e) {
            log.error("Failed to load file from Azure: container={}, blob={}", containerName, filePath, e);
            throw new IOException("Failed to load file from Azure Blob Storage", e);
        }
    }

    @Override
    public InputStream getInputStream(String filePath) throws IOException {
        try {
            BlobClient blobClient = containerClient.getBlobClient(filePath);

            if (!blobClient.exists()) {
                throw new IOException("File not found in Azure Blob Storage: " + filePath);
            }

            return blobClient.openInputStream();

        } catch (BlobStorageException e) {
            if (e.getStatusCode() == 404) {
                throw new IOException("File not found in Azure Blob Storage: " + filePath, e);
            }
            log.error("Failed to get input stream from Azure: container={}, blob={}", containerName, filePath, e);
            throw new IOException("Failed to get input stream from Azure Blob Storage", e);
        } catch (Exception e) {
            log.error("Failed to get input stream from Azure: container={}, blob={}", containerName, filePath, e);
            throw new IOException("Failed to get input stream from Azure Blob Storage", e);
        }
    }

    @Override
    public void delete(String filePath) throws IOException {
        try {
            BlobClient blobClient = containerClient.getBlobClient(filePath);
            blobClient.deleteIfExists();

            log.debug("Deleted file from Azure: container={}, blob={}", containerName, filePath);

        } catch (Exception e) {
            log.error("Failed to delete file from Azure: container={}, blob={}", containerName, filePath, e);
            throw new IOException("Failed to delete file from Azure Blob Storage", e);
        }
    }

    @Override
    public boolean exists(String filePath) {
        try {
            BlobClient blobClient = containerClient.getBlobClient(filePath);
            return blobClient.exists();

        } catch (Exception e) {
            log.error("Failed to check file existence in Azure: container={}, blob={}", containerName, filePath, e);
            return false;
        }
    }

    @Override
    public String getProviderType() {
        return "AZURE_BLOB";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "unnamed";
        }
        // Remove dangerous characters
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
