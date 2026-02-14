package com.platform.repository.acl;

import com.platform.model.entity.UserInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserInvitationRepository extends JpaRepository<UserInvitation, Long> {

    Optional<UserInvitation> findByInviteToken(String inviteToken);

    List<UserInvitation> findByTenantIdOrderByCreatedAtDesc(Long tenantId);

    Optional<UserInvitation> findByIdAndTenantId(Long id, Long tenantId);

    boolean existsByTenantIdAndEmailAndStatus(Long tenantId, String email, String status);
}
