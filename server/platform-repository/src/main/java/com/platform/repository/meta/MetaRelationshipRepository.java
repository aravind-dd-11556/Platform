package com.platform.repository.meta;

import com.platform.model.entity.MetaRelationship;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MetaRelationshipRepository extends JpaRepository<MetaRelationship, Long> {

    Page<MetaRelationship> findByTenantIdAndStatusNot(Long tenantId, String status, Pageable pageable);

    Optional<MetaRelationship> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndText01AndStatusNot(Long tenantId, String name, String status);

    boolean existsByTenantIdAndText01AndIdNotAndStatusNot(Long tenantId, String name, Long id, String status);

    // Phase 5: query by source/target entity ID (bigint01=sourceEntityId, bigint02=targetEntityId)
    List<MetaRelationship> findByTenantIdAndBigint01AndStatusNot(Long tenantId, Long sourceEntityId, String status);

    List<MetaRelationship> findByTenantIdAndBigint02AndStatusNot(Long tenantId, Long targetEntityId, String status);
}
