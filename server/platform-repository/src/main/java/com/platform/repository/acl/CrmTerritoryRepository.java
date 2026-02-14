package com.platform.repository.acl;

import com.platform.model.entity.CrmTerritory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmTerritoryRepository extends JpaRepository<CrmTerritory, Long> {

    List<CrmTerritory> findByTenantIdAndStatusNot(Long tenantId, String status);

    List<CrmTerritory> findByTenantIdAndParentTerritoryIdAndStatusNot(Long tenantId, Long parentId, String status);

    Optional<CrmTerritory> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    boolean existsByTenantIdAndTerritoryCode(Long tenantId, String code);
}
