package com.platform.service.acl;

import com.platform.security.session.SessionTimeoutChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SessionTimeoutCheckerImpl implements SessionTimeoutChecker {

    private final SecurityPolicyService securityPolicyService;

    @Override
    public int getSessionTimeoutMins(Long tenantId) {
        return securityPolicyService.getPolicy(tenantId).getSessionTimeoutMins();
    }
}
