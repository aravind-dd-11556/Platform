package com.platform.security.ip;

import java.util.List;

/**
 * Cross-module interface for IP access control.
 * Defined in platform-security, implemented in platform-service.
 */
public interface IpAccessControlProvider {

    List<String> getIpWhitelist(Long tenantId);

    List<String> getIpBlacklist(Long tenantId);
}
