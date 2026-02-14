package com.platform.repository.acl;

import com.platform.model.entity.OAuthLinkedAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OAuthLinkedAccountRepository extends JpaRepository<OAuthLinkedAccount, Long> {

    Optional<OAuthLinkedAccount> findByTenantIdAndProviderNameAndProviderUserId(
            Long tenantId, String providerName, String providerUserId);

    List<OAuthLinkedAccount> findByUserId(Long userId);

    Optional<OAuthLinkedAccount> findByUserIdAndProviderName(Long userId, String providerName);

    void deleteByUserIdAndProviderName(Long userId, String providerName);
}
