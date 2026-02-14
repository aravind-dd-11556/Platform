package com.platform.security.apikey;

import java.util.List;

public interface ApiKeyAuthenticator {

    ApiKeyAuthResult authenticate(String rawApiKey);

    record ApiKeyAuthResult(
            boolean authenticated,
            Long userId,
            Long tenantId,
            List<Long> roleIds,
            List<String> roleNames,
            String failureReason
    ) {
        public static ApiKeyAuthResult failure(String reason) {
            return new ApiKeyAuthResult(false, null, null, List.of(), List.of(), reason);
        }

        public static ApiKeyAuthResult success(Long userId, Long tenantId, List<Long> roleIds, List<String> roleNames) {
            return new ApiKeyAuthResult(true, userId, tenantId, roleIds, roleNames, null);
        }
    }
}
