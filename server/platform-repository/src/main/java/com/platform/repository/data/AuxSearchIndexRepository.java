package com.platform.repository.data;

import com.platform.model.entity.AuxSearchIndex;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuxSearchIndexRepository extends JpaRepository<AuxSearchIndex, Long> {

    // Find existing index entry for upsert
    Optional<AuxSearchIndex> findByTenantIdAndEntityIdAndRecordId(
            Long tenantId, Long entityId, Long recordId);

    // Delete index on record deletion
    void deleteByTenantIdAndEntityIdAndRecordId(Long tenantId, Long entityId, Long recordId);

    // Update TSVECTOR after saving raw_text
    @Modifying
    @Query(nativeQuery = true,
            value = "UPDATE aux_search_index SET search_text = to_tsvector('english', raw_text) WHERE id = :id")
    void updateSearchVector(@Param("id") Long id);

    // Global full-text search with ranking
    @Query(nativeQuery = true,
            value = "SELECT si.entity_id, si.record_id, si.raw_text, " +
                    "ts_rank(si.search_text, to_tsquery('english', :query)) AS rank " +
                    "FROM aux_search_index si " +
                    "WHERE si.tenant_id = :tenantId " +
                    "AND si.search_text @@ to_tsquery('english', :query) " +
                    "ORDER BY rank DESC LIMIT :lim OFFSET :off")
    List<Object[]> searchGlobal(@Param("tenantId") Long tenantId,
                                 @Param("query") String query,
                                 @Param("lim") int limit,
                                 @Param("off") int offset);

    // Entity-scoped full-text search
    @Query(nativeQuery = true,
            value = "SELECT si.record_id, ts_rank(si.search_text, to_tsquery('english', :query)) AS rank " +
                    "FROM aux_search_index si " +
                    "WHERE si.tenant_id = :tenantId AND si.entity_id = :entityId " +
                    "AND si.search_text @@ to_tsquery('english', :query) " +
                    "ORDER BY rank DESC LIMIT :lim OFFSET :off")
    List<Object[]> searchByEntity(@Param("tenantId") Long tenantId,
                                   @Param("entityId") Long entityId,
                                   @Param("query") String query,
                                   @Param("lim") int limit,
                                   @Param("off") int offset);

    // Count for global search pagination
    @Query(nativeQuery = true,
            value = "SELECT COUNT(*) FROM aux_search_index si " +
                    "WHERE si.tenant_id = :tenantId " +
                    "AND si.search_text @@ to_tsquery('english', :query)")
    long countGlobal(@Param("tenantId") Long tenantId, @Param("query") String query);

    // Count for entity-scoped search pagination
    @Query(nativeQuery = true,
            value = "SELECT COUNT(*) FROM aux_search_index si " +
                    "WHERE si.tenant_id = :tenantId AND si.entity_id = :entityId " +
                    "AND si.search_text @@ to_tsquery('english', :query)")
    long countByEntity(@Param("tenantId") Long tenantId,
                        @Param("entityId") Long entityId,
                        @Param("query") String query);

    // Find all index entries for an entity (for reindexing)
    List<AuxSearchIndex> findAllByTenantIdAndEntityId(Long tenantId, Long entityId);
}
