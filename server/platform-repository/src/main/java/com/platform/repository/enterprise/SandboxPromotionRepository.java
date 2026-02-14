package com.platform.repository.enterprise;

import com.platform.model.entity.enterprise.PromotionStatus;
import com.platform.model.entity.enterprise.SandboxPromotion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SandboxPromotionRepository extends JpaRepository<SandboxPromotion, Long> {

    Optional<SandboxPromotion> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    List<SandboxPromotion> findAllBySandboxIdOrderByCreatedAtDesc(Long sandboxId);

    List<SandboxPromotion> findAllByTargetTenantIdOrderByCreatedAtDesc(Long targetTenantId);

    List<SandboxPromotion> findAllByPromotionStatusAndStatusNot(PromotionStatus promotionStatus, String status);

    List<SandboxPromotion> findAllBySandboxIdAndPromotionStatusAndStatusNot(Long sandboxId, PromotionStatus promotionStatus, String status);
}
