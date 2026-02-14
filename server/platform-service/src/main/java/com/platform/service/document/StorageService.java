package com.platform.service.document;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

public interface StorageService {

    /**
     * Store file and return the relative path from the storage base directory.
     */
    String store(MultipartFile file, String tenantFolder) throws IOException;

    /**
     * Load a file as a Resource by its relative path.
     */
    Resource load(String filePath) throws IOException;

    /**
     * Get input stream for a file (used for migrations)
     */
    InputStream getInputStream(String filePath) throws IOException;

    /**
     * Delete a file by its relative path.
     */
    void delete(String filePath) throws IOException;

    /**
     * Check if a file exists.
     */
    boolean exists(String filePath);

    /**
     * Get the provider type for this storage service
     * Returns provider identifier (e.g., "AWS_S3", "GCP_GCS", "AZURE_BLOB", "LOCAL")
     */
    String getProviderType();
}
