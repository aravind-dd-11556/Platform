package com.platform.repository.acl;

import com.platform.model.entity.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    List<ApiKey> findByKeyPrefix(String prefix);

    List<ApiKey> findByTenantIdAndUserIdAndStatusNot(Long tenantId, Long userId, String status);

    List<ApiKey> findByTenantIdAndStatusNot(Long tenantId, String status);

    Optional<ApiKey> findByIdAndTenantId(Long id, Long tenantId);
}
