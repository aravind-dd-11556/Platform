package com.platform.service.document;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class LocalFileStorageService implements StorageService {

    private final Path basePath;

    public LocalFileStorageService(@Value("${platform.storage.local.base-path:./uploads}") String basePathStr) {
        this.basePath = Paths.get(basePathStr).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.basePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory: " + this.basePath, e);
        }
    }

    @Override
    public String store(MultipartFile file, String tenantFolder) throws IOException {
        // Build path: {tenantId}/{yyyy/MM/dd}/{uuid}_{sanitizedName}
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;

        String relativePath = tenantFolder + "/" + datePath + "/" + uniqueName;
        Path targetPath = basePath.resolve(relativePath).normalize();

        // Ensure target is within base path (prevent path traversal)
        if (!targetPath.startsWith(basePath)) {
            throw new IOException("Invalid storage path");
        }

        Files.createDirectories(targetPath.getParent());
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        log.debug("Stored file: {}", relativePath);
        return relativePath;
    }

    @Override
    public Resource load(String filePath) throws IOException {
        Path path = basePath.resolve(filePath).normalize();
        if (!path.startsWith(basePath)) {
            throw new IOException("Invalid file path");
        }
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                throw new IOException("File not found: " + filePath);
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IOException("Invalid file path: " + filePath, e);
        }
    }

    @Override
    public InputStream getInputStream(String filePath) throws IOException {
        Path path = basePath.resolve(filePath).normalize();
        if (!path.startsWith(basePath)) {
            throw new IOException("Invalid file path");
        }
        if (!Files.exists(path)) {
            throw new IOException("File not found: " + filePath);
        }
        return Files.newInputStream(path);
    }

    @Override
    public void delete(String filePath) throws IOException {
        Path path = basePath.resolve(filePath).normalize();
        if (!path.startsWith(basePath)) {
            throw new IOException("Invalid file path");
        }
        Files.deleteIfExists(path);
        log.debug("Deleted file: {}", filePath);
    }

    @Override
    public boolean exists(String filePath) {
        Path path = basePath.resolve(filePath).normalize();
        return path.startsWith(basePath) && Files.exists(path);
    }

    @Override
    public String getProviderType() {
        return "LOCAL";
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "unnamed";
        }
        // Remove path separators and dangerous characters
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
