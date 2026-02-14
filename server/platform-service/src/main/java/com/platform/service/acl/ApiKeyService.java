package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.ApiKeyCreateRequest;
import com.platform.model.dto.acl.ApiKeyResponse;
import com.platform.model.entity.AclRole;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.ApiKey;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.acl.ApiKeyRepository;
import com.platform.security.apikey.ApiKeyAuthenticator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class ApiKeyService implements ApiKeyAuthenticator {

    private final ApiKeyRepository apiKeyRepository;
    private final AclUserRepository userRepository;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public ApiKeyResponse create(Long tenantId, Long userId, ApiKeyCreateRequest request) {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        String rawKey = "pk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String prefix = rawKey.substring(3, 11);
        String hash = sha256Hex(rawKey);

        Instant expiresAt = null;
        if (request.getExpiresAt() != null && !request.getExpiresAt().isBlank()) {
            expiresAt = Instant.parse(request.getExpiresAt());
        }

        ApiKey apiKey = ApiKey.builder()
                .tenantId(tenantId)
                .userId(userId)
                .name(request.getName())
                .keyPrefix(prefix)
                .keyHash(hash)
                .scopes(request.getScopes())
                .ipWhitelist(request.getIpWhitelist())
                .expiresAt(expiresAt)
                .createdBy(userId)
                .build();

        ApiKey saved = apiKeyRepository.save(apiKey);
        log.info("API key created: id={}, name={}, prefix={}", saved.getId(), saved.getName(), prefix);

        ApiKeyResponse response = toResponse(saved);
        response.setPlainTextKey(rawKey);
        return response;
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> listByUser(Long tenantId, Long userId) {
        return apiKeyRepository.findByTenantIdAndUserIdAndStatusNot(tenantId, userId, StatusConstants.DELETED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ApiKeyResponse> listAll(Long tenantId) {
        return apiKeyRepository.findByTenantIdAndStatusNot(tenantId, StatusConstants.DELETED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ApiKeyResponse getById(Long id, Long tenantId) {
        ApiKey key = apiKeyRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("ApiKey", id));
        return toResponse(key);
    }

    public void revoke(Long id, Long tenantId, Long userId) {
        ApiKey key = apiKeyRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("ApiKey", id));
        // Only owner or admin can revoke
        if (!key.getUserId().equals(userId)) {
            throw new PlatformException("You can only revoke your own API keys",
                    HttpStatus.FORBIDDEN, "ACCESS_DENIED");
        }
        key.setStatus(StatusConstants.DELETED);
        apiKeyRepository.save(key);
        log.info("API key revoked: id={}", id);
    }

    public void adminRevoke(Long id, Long tenantId) {
        ApiKey key = apiKeyRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new EntityNotFoundException("ApiKey", id));
        key.setStatus(StatusConstants.DELETED);
        apiKeyRepository.save(key);
        log.info("API key revoked by admin: id={}", id);
    }

    @Override
    public ApiKeyAuthResult authenticate(String rawApiKey) {
        if (rawApiKey == null || rawApiKey.length() < 11 || !rawApiKey.startsWith("pk_")) {
            return ApiKeyAuthResult.failure("Invalid API key format");
        }

        String prefix = rawApiKey.substring(3, 11);
        String hash = sha256Hex(rawApiKey);

        List<ApiKey> keys = apiKeyRepository.findByKeyPrefix(prefix);
        for (ApiKey key : keys) {
            if (!key.getKeyHash().equals(hash)) continue;
            if (StatusConstants.DELETED.equals(key.getStatus()) || !"ACTIVE".equals(key.getStatus())) {
                return ApiKeyAuthResult.failure("API key is revoked");
            }
            if (key.getExpiresAt() != null && Instant.now().isAfter(key.getExpiresAt())) {
                return ApiKeyAuthResult.failure("API key is expired");
            }

            // Update usage stats
            key.setLastUsedAt(Instant.now());
            key.setUsageCount(key.getUsageCount() + 1);
            apiKeyRepository.save(key);

            // Load user for roles
            AclUser user = userRepository
                    .findByIdAndTenantIdAndStatusNot(key.getUserId(), key.getTenantId(), StatusConstants.DELETED)
                    .orElse(null);
            if (user == null) {
                return ApiKeyAuthResult.failure("API key owner not found");
            }

            List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();
            List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();

            return ApiKeyAuthResult.success(user.getId(), key.getTenantId(), roleIds, roleNames);
        }

        return ApiKeyAuthResult.failure("Invalid API key");
    }

    private ApiKeyResponse toResponse(ApiKey key) {
        return ApiKeyResponse.builder()
                .id(key.getId())
                .name(key.getName())
                .keyPrefix(key.getKeyPrefix())
                .scopes(key.getScopes())
                .ipWhitelist(key.getIpWhitelist())
                .expiresAt(key.getExpiresAt() != null ? key.getExpiresAt().toString() : null)
                .lastUsedAt(key.getLastUsedAt() != null ? key.getLastUsedAt().toString() : null)
                .usageCount(key.getUsageCount())
                .status(key.getStatus())
                .createdAt(key.getCreatedAt() != null ? key.getCreatedAt().toString() : null)
                .build();
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
