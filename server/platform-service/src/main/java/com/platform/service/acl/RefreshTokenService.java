package com.platform.service.acl;

import com.platform.common.exception.PlatformException;
import com.platform.model.entity.AclRefreshToken;
import com.platform.model.entity.SecurityPolicy;
import com.platform.repository.acl.AclRefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {

    private final AclRefreshTokenRepository refreshTokenRepository;
    private final SecurityPolicyService securityPolicyService;

    @Value("${platform.security.refresh-token.expiration-days:7}")
    private int refreshTokenExpirationDays;

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Create a new refresh token family (called at login).
     * Returns the raw token string (only time it's available in plaintext).
     */
    @Transactional
    public String createRefreshToken(Long userId, Long tenantId) {
        String rawToken = generateRawToken();
        String tokenHash = sha256(rawToken);
        Instant now = Instant.now();

        AclRefreshToken entity = AclRefreshToken.builder()
                .tenantId(tenantId)
                .userId(userId)
                .tokenHash(tokenHash)
                .familyId(UUID.randomUUID())
                .expiresAt(now.plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .sessionStartedAt(now)
                .createdAt(now)
                .build();

        refreshTokenRepository.save(entity);
        return rawToken;
    }

    /**
     * Rotate a refresh token: validate old, issue new, mark old as replaced.
     * Returns a RefreshResult with userId, tenantId, and new raw refresh token.
     */
    @Transactional
    public RefreshResult rotateRefreshToken(String rawRefreshToken) {
        String tokenHash = sha256(rawRefreshToken);
        Instant now = Instant.now();

        AclRefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new PlatformException(
                        "Invalid refresh token", HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN"));

        // 1. Theft detection: token already revoked or already replaced
        if (Boolean.TRUE.equals(existing.getRevoked()) || existing.getReplacedById() != null) {
            log.warn("Refresh token replay detected! Revoking family: {}, userId: {}",
                    existing.getFamilyId(), existing.getUserId());
            refreshTokenRepository.revokeAllByFamilyId(existing.getFamilyId(), now);
            throw new PlatformException(
                    "Token reuse detected. All sessions revoked for security.",
                    HttpStatus.UNAUTHORIZED, "TOKEN_REUSE_DETECTED");
        }

        // 2. Check expiry
        if (existing.getExpiresAt().isBefore(now)) {
            throw new PlatformException(
                    "Refresh token expired", HttpStatus.UNAUTHORIZED, "REFRESH_TOKEN_EXPIRED");
        }

        // 3. Check session timeout (from security policy)
        SecurityPolicy policy = securityPolicyService.getPolicy(existing.getTenantId());
        int sessionTimeoutMins = policy.getSessionTimeoutMins();
        if (existing.getSessionStartedAt().plus(sessionTimeoutMins, ChronoUnit.MINUTES).isBefore(now)) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new PlatformException(
                    "Session timeout exceeded. Please log in again.",
                    HttpStatus.UNAUTHORIZED, "SESSION_TIMEOUT");
        }

        // 4. Create new refresh token in the same family
        String newRawToken = generateRawToken();
        String newTokenHash = sha256(newRawToken);

        AclRefreshToken newEntity = AclRefreshToken.builder()
                .tenantId(existing.getTenantId())
                .userId(existing.getUserId())
                .tokenHash(newTokenHash)
                .familyId(existing.getFamilyId())
                .expiresAt(now.plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .sessionStartedAt(existing.getSessionStartedAt())
                .createdAt(now)
                .build();

        AclRefreshToken saved = refreshTokenRepository.save(newEntity);

        // 5. Mark old token as replaced
        existing.setReplacedById(saved.getId());
        existing.setRevoked(true);
        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        return new RefreshResult(existing.getUserId(), existing.getTenantId(), newRawToken);
    }

    @Transactional
    public void revokeAllUserTokens(Long userId, Long tenantId) {
        int count = refreshTokenRepository.revokeAllByUserIdAndTenantId(userId, tenantId, Instant.now());
        log.info("Revoked {} refresh tokens for user {} tenant {}", count, userId, tenantId);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    public record RefreshResult(Long userId, Long tenantId, String newRefreshToken) {}
}
