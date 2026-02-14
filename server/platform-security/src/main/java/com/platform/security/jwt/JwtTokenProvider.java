package com.platform.security.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.List;

@Component
@Slf4j
public class JwtTokenProvider {

    @Value("${platform.security.jwt.secret}")
    private String jwtSecret;

    @Value("${platform.security.jwt.expiration-ms:900000}")
    private long jwtExpirationMs;

    private SecretKey key;

    @PostConstruct
    public void init() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(Long userId, String username, Long tenantId,
                                Collection<String> roles, Collection<Long> roleIds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("tenantId", tenantId)
                .claim("roles", roles)
                .claim("roleIds", roleIds)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public String getUsername(String token) {
        return getClaims(token).getSubject();
    }

    public Long getUserId(String token) {
        Object value = getClaims(token).get("userId");
        return value instanceof Number n ? n.longValue() : null;
    }

    public Long getTenantId(String token) {
        Object value = getClaims(token).get("tenantId");
        return value instanceof Number n ? n.longValue() : null;
    }

    @SuppressWarnings("unchecked")
    public List<String> getRoles(String token) {
        return getClaims(token).get("roles", List.class);
    }

    public List<Long> getRoleIds(String token) {
        List<?> raw = getClaims(token).get("roleIds", List.class);
        if (raw == null) return List.of();
        return raw.stream()
                .map(v -> v instanceof Number n ? n.longValue() : Long.parseLong(v.toString()))
                .toList();
    }

    public String generatePasswordExpiredToken(Long userId, String username, Long tenantId,
                                                Collection<String> roles, Collection<Long> roleIds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + 300_000); // 5 minutes

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("tenantId", tenantId)
                .claim("roles", roles)
                .claim("roleIds", roleIds)
                .claim("passwordExpired", true)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public boolean isPasswordExpiredToken(String token) {
        try {
            Claims claims = getClaims(token);
            return Boolean.TRUE.equals(claims.get("passwordExpired", Boolean.class));
        } catch (Exception e) {
            return false;
        }
    }

    public Instant getIssuedAt(String token) {
        Date issuedAt = getClaims(token).getIssuedAt();
        return issuedAt != null ? issuedAt.toInstant() : null;
    }

    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    public String generateMfaChallengeToken(Long userId, Long tenantId) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + 300_000); // 5 minutes

        return Jwts.builder()
                .subject("mfa_challenge")
                .claim("userId", userId)
                .claim("tenantId", tenantId)
                .claim("mfaPending", true)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public boolean isMfaChallengeToken(String token) {
        try {
            Claims claims = getClaims(token);
            return Boolean.TRUE.equals(claims.get("mfaPending", Boolean.class));
        } catch (Exception e) {
            return false;
        }
    }

    public long getExpirationMs() {
        return jwtExpirationMs;
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
