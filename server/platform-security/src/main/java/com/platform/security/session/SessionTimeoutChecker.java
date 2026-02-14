package com.platform.security.session;

/**
 * Cross-module interface for checking per-tenant session timeout.
 * Interface lives in platform-security; implementation in platform-service.
 */
public interface SessionTimeoutChecker {

    /**
     * Returns the session timeout in minutes for the given tenant.
     */
    int getSessionTimeoutMins(Long tenantId);
}
