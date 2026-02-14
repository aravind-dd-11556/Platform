package com.platform.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "aux_file")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuxFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "field_name")
    private String fieldName;

    @Column(name = "file_name", nullable = false, length = 500)
    private String fileName;

    @Column(name = "file_path", nullable = false, length = 1000)
    private String filePath;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "mime_type")
    private String mimeType;

    @Builder.Default
    @Column(name = "storage_type", length = 20)
    private String storageType = "local";

    @Column(length = 128)
    private String checksum;

    @Builder.Default
    @Column(length = 20, nullable = false)
    private String status = "ACTIVE";

    @Column(columnDefinition = "TEXT")
    private String description;

    @Builder.Default
    @Column(name = "version_number", nullable = false)
    private Integer versionNumber = 1;

    @Column(name = "parent_file_id")
    private Long parentFileId;

    @Builder.Default
    @Column(name = "is_latest", nullable = false)
    private Boolean isLatest = true;

    @Column(name = "folder_path", length = 1000)
    private String folderPath;

    @Column(length = 1000)
    private String tags;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
