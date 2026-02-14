package com.platform.service.acl;

import com.platform.model.entity.AclEntityAccess;
import com.platform.repository.acl.AclEntityAccessRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class EntityAccessService {

    private final AclEntityAccessRepository entityAccessRepository;

    public boolean hasAccess(Long tenantId, Long entityId, Long userId, List<Long> roleIds, String action) {
        List<AclEntityAccess> userRules = entityAccessRepository
                .findByTenantIdAndEntityIdAndUserId(tenantId, entityId, userId);

        List<AclEntityAccess> roleRules = (roleIds != null && !roleIds.isEmpty())
                ? entityAccessRepository.findByTenantIdAndEntityIdAndRoleIdIn(tenantId, entityId, roleIds)
                : List.of();

        List<AclEntityAccess> allRules = new ArrayList<>();
        allRules.addAll(userRules);
        allRules.addAll(roleRules);

        // If no rules exist, allow access (open by default for Phase 4)
        if (allRules.isEmpty()) {
            return true;
        }

        // DENY rules take precedence over ALLOW rules
        boolean hasDeny = allRules.stream()
                .anyMatch(r -> "DENY".equals(r.getAccessType()));
        if (hasDeny) {
            return false;
        }

        return allRules.stream()
                .anyMatch(r -> "ALLOW".equals(r.getAccessType()));
    }
}
