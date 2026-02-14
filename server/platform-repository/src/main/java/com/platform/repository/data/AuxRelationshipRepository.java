package com.platform.repository.data;

import com.platform.model.entity.AuxRelationship;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuxRelationshipRepository extends JpaRepository<AuxRelationship, Long> {

    Page<AuxRelationship> findByTenantIdAndSourceEntityIdAndSourceRecordId(
            Long tenantId, Long sourceEntityId, Long sourceRecordId, Pageable pageable);

    List<AuxRelationship> findByTenantIdAndSourceEntityIdAndSourceRecordIdAndTargetEntityId(
            Long tenantId, Long sourceEntityId, Long sourceRecordId, Long targetEntityId);

    Optional<AuxRelationship> findByTenantIdAndSourceEntityIdAndSourceRecordIdAndTargetEntityIdAndTargetRecordId(
            Long tenantId, Long sourceEntityId, Long sourceRecordId,
            Long targetEntityId, Long targetRecordId);

    Page<AuxRelationship> findByTenantIdAndTargetEntityIdAndTargetRecordId(
            Long tenantId, Long targetEntityId, Long targetRecordId, Pageable pageable);
}
