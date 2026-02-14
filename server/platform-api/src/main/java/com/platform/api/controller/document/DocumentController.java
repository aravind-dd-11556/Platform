package com.platform.api.controller.document;

import com.platform.common.response.ApiResponse;
import com.platform.model.dto.document.DocumentActivityResponse;
import com.platform.model.dto.document.DocumentUpdateRequest;
import com.platform.model.dto.document.DocumentUploadResponse;
import com.platform.model.entity.AuxFile;
import com.platform.service.document.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Document upload, download, versioning and management")
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a document")
    public ApiResponse<DocumentUploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "entityId", required = false) Long entityId,
            @RequestParam(value = "recordId", required = false) Long recordId,
            @RequestParam(value = "folderPath", required = false) String folderPath,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "tags", required = false) String[] tags) {
        return ApiResponse.success(documentService.upload(file, entityId, recordId, folderPath, description, tags));
    }

    @GetMapping
    @Operation(summary = "List all documents (latest versions)")
    public ApiResponse<List<DocumentUploadResponse>> listAll() {
        return ApiResponse.success(documentService.listAll());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get document metadata")
    public ApiResponse<DocumentUploadResponse> getById(@PathVariable Long id) {
        return ApiResponse.success(documentService.getById(id));
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download a document")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        AuxFile fileEntity = documentService.getFileEntity(id);
        Resource resource = documentService.download(id);

        String encodedFileName = URLEncoder.encode(fileEntity.getFileName(), StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        fileEntity.getMimeType() != null ? fileEntity.getMimeType() : "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedFileName)
                .body(resource);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update document metadata")
    public ApiResponse<DocumentUploadResponse> updateMetadata(
            @PathVariable Long id,
            @RequestBody DocumentUpdateRequest request) {
        return ApiResponse.success(documentService.updateMetadata(id, request));
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a new version of a document")
    public ApiResponse<DocumentUploadResponse> uploadNewVersion(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(documentService.uploadNewVersion(id, file));
    }

    @GetMapping("/{id}/versions")
    @Operation(summary = "Get version history of a document")
    public ApiResponse<List<DocumentUploadResponse>> getVersionHistory(@PathVariable Long id) {
        return ApiResponse.success(documentService.getVersionHistory(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a document (soft delete)")
    public void delete(@PathVariable Long id) {
        documentService.delete(id);
    }

    @GetMapping("/search")
    @Operation(summary = "Search documents by file name")
    public ApiResponse<List<DocumentUploadResponse>> search(@RequestParam("q") String query) {
        return ApiResponse.success(documentService.search(query));
    }

    @GetMapping("/folder")
    @Operation(summary = "List documents by folder path")
    public ApiResponse<List<DocumentUploadResponse>> listByFolder(@RequestParam("path") String folderPath) {
        return ApiResponse.success(documentService.listByFolder(folderPath));
    }

    @GetMapping("/record/{entityId}/{recordId}")
    @Operation(summary = "List documents attached to a record")
    public ApiResponse<List<DocumentUploadResponse>> listForRecord(
            @PathVariable Long entityId,
            @PathVariable Long recordId) {
        return ApiResponse.success(documentService.listForRecord(entityId, recordId));
    }

    @GetMapping("/{id}/activity")
    @Operation(summary = "Get document activity log")
    public ApiResponse<List<DocumentActivityResponse>> getActivityLog(@PathVariable Long id) {
        return ApiResponse.success(documentService.getActivityLog(id));
    }
}
