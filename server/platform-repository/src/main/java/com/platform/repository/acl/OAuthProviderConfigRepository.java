package com.platform.repository.acl;

import com.platform.model.entity.OAuthProviderConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OAuthProviderConfigRepository extends JpaRepository<OAuthProviderConfig, Long> {

    List<OAuthProviderConfig> findByTenantId(Long tenantId);

    List<OAuthProviderConfig> findByTenantIdAndEnabledTrue(Long tenantId);

    Optional<OAuthProviderConfig> findByTenantIdAndProviderName(Long tenantId, String providerName);

    Optional<OAuthProviderConfig> findByIdAndTenantId(Long id, Long tenantId);
}
