package com.platform.repository.acl;

import com.platform.model.entity.CrmTerritoryUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CrmTerritoryUserRepository extends JpaRepository<CrmTerritoryUser, Long> {

    List<CrmTerritoryUser> findByTenantIdAndTerritoryId(Long tenantId, Long territoryId);

    List<CrmTerritoryUser> findByTenantIdAndUserId(Long tenantId, Long userId);

    Optional<CrmTerritoryUser> findByTenantIdAndTerritoryIdAndUserId(Long tenantId, Long territoryId, Long userId);

    void deleteByTenantIdAndTerritoryIdAndUserId(Long tenantId, Long territoryId, Long userId);

    @Query("SELECT t.userId FROM CrmTerritoryUser t WHERE t.tenantId = :tenantId AND t.territoryId = :territoryId")
    List<Long> findUserIdsByTenantIdAndTerritoryId(Long tenantId, Long territoryId);
}
