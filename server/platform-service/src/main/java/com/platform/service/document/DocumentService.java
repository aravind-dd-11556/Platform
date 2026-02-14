package com.platform.service.document;

import com.platform.common.constants.StatusConstants;
import com.platform.common.context.TenantContext;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.ValidationException;
import com.platform.model.dto.document.DocumentActivityResponse;
import com.platform.model.dto.document.DocumentUpdateRequest;
import com.platform.model.dto.document.DocumentUploadResponse;
import com.platform.model.entity.AuxFile;
import com.platform.model.entity.DocumentActivityLog;
import com.platform.repository.document.AuxFileRepository;
import com.platform.repository.document.DocumentActivityLogRepository;
import com.platform.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final AuxFileRepository fileRepository;
    private final DocumentActivityLogRepository activityLogRepository;
    private final com.platform.service.infrastructure.storage.StorageServiceFactory storageServiceFactory;

    @Value("${platform.storage.max-file-size-mb:50}")
    private int maxFileSizeMb;

    @Value("${platform.storage.allowed-extensions:pdf,doc,docx,xls,xlsx,ppt,pptx,txt,csv,png,jpg,jpeg,gif,svg,zip}")
    private String allowedExtensions;

    public DocumentUploadResponse upload(MultipartFile file, Long entityId, Long recordId,
                                          String folderPath, String description, String[] tags) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        Long userId = SecurityUtils.getCurrentUserId();

        validateFile(file);

        // Compute checksum before storing (stream consumed once)
        String checksum = computeChecksum(file);

        try {
            StorageService storageService = storageServiceFactory.getStorageService();
            String storedPath = storageService.store(file, String.valueOf(tenantId));

            AuxFile auxFile = AuxFile.builder()
                    .tenantId(tenantId)
                    .entityId(entityId)
                    .recordId(recordId)
                    .fileName(file.getOriginalFilename())
                    .filePath(storedPath)
                    .fileSize(file.getSize())
                    .mimeType(file.getContentType())
                    .storageType(storageService.getProviderType())
                    .checksum(checksum)
                    .status(StatusConstants.ACTIVE)
                    .description(description)
                    .versionNumber(1)
                    .isLatest(true)
                    .folderPath(folderPath)
                    .tags(tags != null ? String.join(",", tags) : null)
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build();

            AuxFile saved = fileRepository.save(auxFile);
            logActivity(saved.getId(), tenantId, userId, "UPLOADED", "File uploaded: " + saved.getFileName());
            log.info("Uploaded document: id={}, name={}", saved.getId(), saved.getFileName());

            return toResponse(saved);
        } catch (IOException e) {
            throw new ValidationException("Failed to store file: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public DocumentUploadResponse getById(Long id) {
        AuxFile file = findFile(id);
        return toResponse(file);
    }

    @Transactional(readOnly = true)
    public Resource download(Long id) {
        AuxFile file = findFile(id);
        try {
            StorageService storageService = storageServiceFactory.getStorageService();
            Resource resource = storageService.load(file.getFilePath());
            logActivity(id, file.getTenantId(), SecurityUtils.getCurrentUserId(), "DOWNLOADED", null);
            return resource;
        } catch (IOException e) {
            throw new ValidationException("Failed to load file: " + e.getMessage());
        }
    }

    /**
     * Get the AuxFile entity for download (needed by controller for filename/content-type).
     */
    @Transactional(readOnly = true)
    public AuxFile getFileEntity(Long id) {
        return findFile(id);
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> listAll() {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return fileRepository.findAllByTenantIdAndIsLatestAndStatusNot(tenantId, true, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> listForRecord(Long entityId, Long recordId) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return fileRepository.findAllByTenantIdAndEntityIdAndRecordIdAndIsLatestAndStatusNot(
                        tenantId, entityId, recordId, true, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> search(String query) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return fileRepository.searchByFileName(tenantId, query, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> listByFolder(String folderPath) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return fileRepository.findAllByTenantIdAndFolderPathAndIsLatestAndStatusNot(
                        tenantId, folderPath, true, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public DocumentUploadResponse updateMetadata(Long id, DocumentUpdateRequest request) {
        AuxFile file = findFile(id);
        Long userId = SecurityUtils.getCurrentUserId();

        if (request.getDescription() != null) {
            file.setDescription(request.getDescription());
        }
        if (request.getFolderPath() != null) {
            file.setFolderPath(request.getFolderPath());
        }
        if (request.getTags() != null) {
            file.setTags(String.join(",", request.getTags()));
        }
        file.setUpdatedBy(userId);

        AuxFile saved = fileRepository.save(file);
        logActivity(id, file.getTenantId(), userId, "METADATA_UPDATED", null);
        return toResponse(saved);
    }

    public DocumentUploadResponse uploadNewVersion(Long id, MultipartFile file) {
        AuxFile existing = findFile(id);
        Long tenantId = existing.getTenantId();
        Long userId = SecurityUtils.getCurrentUserId();

        validateFile(file);
        String checksum = computeChecksum(file);

        // Find the root document (the original first version)
        Long rootId = existing.getParentFileId() != null ? existing.getParentFileId() : existing.getId();

        // Mark current latest as not-latest
        fileRepository.markNotLatest(tenantId, existing.getId(), StatusConstants.DELETED);

        try {
            StorageService storageService = storageServiceFactory.getStorageService();
            String storedPath = storageService.store(file, String.valueOf(tenantId));

            AuxFile newVersion = AuxFile.builder()
                    .tenantId(tenantId)
                    .entityId(existing.getEntityId())
                    .recordId(existing.getRecordId())
                    .fieldName(existing.getFieldName())
                    .fileName(file.getOriginalFilename())
                    .filePath(storedPath)
                    .fileSize(file.getSize())
                    .mimeType(file.getContentType())
                    .storageType(storageService.getProviderType())
                    .checksum(checksum)
                    .status(StatusConstants.ACTIVE)
                    .description(existing.getDescription())
                    .versionNumber(existing.getVersionNumber() + 1)
                    .parentFileId(rootId)
                    .isLatest(true)
                    .folderPath(existing.getFolderPath())
                    .tags(existing.getTags())
                    .createdBy(userId)
                    .updatedBy(userId)
                    .build();

            AuxFile saved = fileRepository.save(newVersion);
            logActivity(saved.getId(), tenantId, userId, "NEW_VERSION",
                    "Version " + saved.getVersionNumber() + " uploaded");
            log.info("Uploaded new version: id={}, version={}", saved.getId(), saved.getVersionNumber());

            return toResponse(saved);
        } catch (IOException e) {
            throw new ValidationException("Failed to store file: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<DocumentUploadResponse> getVersionHistory(Long id) {
        AuxFile file = findFile(id);
        Long tenantId = file.getTenantId();
        Long rootId = file.getParentFileId() != null ? file.getParentFileId() : file.getId();

        return fileRepository.findVersionHistory(tenantId, rootId, StatusConstants.DELETED)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public void delete(Long id) {
        AuxFile file = findFile(id);
        file.setStatus(StatusConstants.DELETED);
        fileRepository.save(file);
        logActivity(id, file.getTenantId(), SecurityUtils.getCurrentUserId(), "DELETED", null);
        log.info("Soft-deleted document: id={}", id);
    }

    @Transactional(readOnly = true)
    public List<DocumentActivityResponse> getActivityLog(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        // Verify document exists
        findFile(id);
        return activityLogRepository.findAllByTenantIdAndDocumentIdOrderByCreatedAtDesc(tenantId, id)
                .stream().map(this::toActivityResponse).collect(Collectors.toList());
    }

    // --- Private helpers ---

    private AuxFile findFile(Long id) {
        Long tenantId = TenantContext.getTenantIdOrDefault();
        return fileRepository.findByIdAndTenantIdAndStatusNot(id, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("Document", id));
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ValidationException("File is required");
        }
        if (file.getSize() > (long) maxFileSizeMb * 1024 * 1024) {
            throw new ValidationException("File size exceeds maximum of " + maxFileSizeMb + "MB");
        }
        String originalName = file.getOriginalFilename();
        if (originalName != null && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
            Set<String> allowed = Set.of(allowedExtensions.split(","));
            if (!allowed.contains(ext)) {
                throw new ValidationException("File type '" + ext + "' is not allowed");
            }
        }
    }

    private String computeChecksum(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = is.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException e) {
            log.warn("Failed to compute checksum", e);
            return null;
        }
    }

    private void logActivity(Long documentId, Long tenantId, Long userId, String activityType, String details) {
        DocumentActivityLog logEntry = DocumentActivityLog.builder()
                .tenantId(tenantId)
                .documentId(documentId)
                .userId(userId)
                .activityType(activityType)
                .details(details)
                .build();
        activityLogRepository.save(logEntry);
    }

    private DocumentUploadResponse toResponse(AuxFile file) {
        return DocumentUploadResponse.builder()
                .id(file.getId())
                .fileName(file.getFileName())
                .fileSize(file.getFileSize())
                .mimeType(file.getMimeType())
                .folderPath(file.getFolderPath())
                .description(file.getDescription())
                .tags(file.getTags() != null ? file.getTags().split(",") : null)
                .versionNumber(file.getVersionNumber())
                .isLatest(file.getIsLatest())
                .entityId(file.getEntityId())
                .recordId(file.getRecordId())
                .checksum(file.getChecksum())
                .createdAt(file.getCreatedAt() != null ? file.getCreatedAt().toString() : null)
                .updatedAt(file.getUpdatedAt() != null ? file.getUpdatedAt().toString() : null)
                .createdBy(file.getCreatedBy())
                .build();
    }

    private DocumentActivityResponse toActivityResponse(DocumentActivityLog log) {
        return DocumentActivityResponse.builder()
                .id(log.getId())
                .documentId(log.getDocumentId())
                .userId(log.getUserId())
                .activityType(log.getActivityType())
                .details(log.getDetails())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt() != null ? log.getCreatedAt().toString() : null)
                .build();
    }
}
