package com.platform.service.acl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.repository.acl.SecurityPolicyRepository;
import com.platform.security.ip.IpAccessControlProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class IpAccessControlProviderImpl implements IpAccessControlProvider {

    private final SecurityPolicyRepository securityPolicyRepository;
    private final ObjectMapper objectMapper;

    @Override
    public List<String> getIpWhitelist(Long tenantId) {
        return getIpList(tenantId, true);
    }

    @Override
    public List<String> getIpBlacklist(Long tenantId) {
        return getIpList(tenantId, false);
    }

    private List<String> getIpList(Long tenantId, boolean whitelist) {
        return securityPolicyRepository.findByTenantId(tenantId)
                .map(policy -> {
                    String json = whitelist ? policy.getIpWhitelist() : policy.getIpBlacklist();
                    return parseIpList(json);
                })
                .orElse(List.of());
    }

    private List<String> parseIpList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Failed to parse IP list JSON: {}", e.getMessage());
            return List.of();
        }
    }
}
