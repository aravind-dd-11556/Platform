package com.platform.repository.document;

import com.platform.model.entity.AuxFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuxFileRepository extends JpaRepository<AuxFile, Long> {

    Optional<AuxFile> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    // List latest versions for a tenant
    List<AuxFile> findAllByTenantIdAndIsLatestAndStatusNot(
            Long tenantId, Boolean isLatest, String status);

    // List files for a specific record
    List<AuxFile> findAllByTenantIdAndEntityIdAndRecordIdAndIsLatestAndStatusNot(
            Long tenantId, Long entityId, Long recordId, Boolean isLatest, String status);

    // List by folder
    List<AuxFile> findAllByTenantIdAndFolderPathAndIsLatestAndStatusNot(
            Long tenantId, String folderPath, Boolean isLatest, String status);

    // Search by file name (case-insensitive)
    @Query("SELECT f FROM AuxFile f WHERE f.tenantId = :tenantId " +
            "AND f.isLatest = true AND f.status <> :excludeStatus " +
            "AND LOWER(f.fileName) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<AuxFile> searchByFileName(@Param("tenantId") Long tenantId,
                                   @Param("query") String query,
                                   @Param("excludeStatus") String excludeStatus);

    // Mark previous versions as not latest
    @Modifying
    @Query("UPDATE AuxFile f SET f.isLatest = false, f.updatedAt = CURRENT_TIMESTAMP " +
            "WHERE f.tenantId = :tenantId AND f.id = :fileId AND f.status <> :excludeStatus")
    void markNotLatest(@Param("tenantId") Long tenantId,
                       @Param("fileId") Long fileId,
                       @Param("excludeStatus") String excludeStatus);

    // Get all versions of a document (by parent chain)
    @Query("SELECT f FROM AuxFile f WHERE f.tenantId = :tenantId AND f.status <> :excludeStatus " +
            "AND (f.id = :rootId OR f.parentFileId = :rootId) ORDER BY f.versionNumber DESC")
    List<AuxFile> findVersionHistory(@Param("tenantId") Long tenantId,
                                     @Param("rootId") Long rootId,
                                     @Param("excludeStatus") String excludeStatus);
}
