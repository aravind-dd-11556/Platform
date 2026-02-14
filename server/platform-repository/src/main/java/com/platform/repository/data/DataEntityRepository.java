package com.platform.repository.data;

import com.platform.model.entity.DataEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface DataEntityRepository extends JpaRepository<DataEntity, Long>, JpaSpecificationExecutor<DataEntity> {

    Optional<DataEntity> findByIdAndTenantIdAndEntityIdAndStatusNot(
            Long id, Long tenantId, Long entityId, String status);

    Page<DataEntity> findByTenantIdAndEntityIdAndStatusNot(
            Long tenantId, Long entityId, String status, Pageable pageable);

    // Phase 5: batch lookup by IDs within an entity
    List<DataEntity> findByTenantIdAndEntityIdAndIdInAndStatusNot(
            Long tenantId, Long entityId, Collection<Long> ids, String status);

    List<DataEntity> findByTenantIdAndEntityIdAndStatusNot(
            Long tenantId, Long entityId, String status);

    long countByTenantIdAndEntityIdAndStatusNot(
            Long tenantId, Long entityId, String status);
}
