package com.platform.service.acl;

import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.SecurityPolicyResponse;
import com.platform.model.dto.acl.SecurityPolicyUpdateRequest;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.LoginAttempt;
import com.platform.model.entity.PasswordHistory;
import com.platform.model.entity.SecurityPolicy;
import com.platform.repository.acl.LoginAttemptRepository;
import com.platform.repository.acl.PasswordHistoryRepository;
import com.platform.repository.acl.SecurityPolicyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityPolicyService {

    private final SecurityPolicyRepository policyRepository;
    private final LoginAttemptRepository loginAttemptRepository;
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public SecurityPolicy getPolicy(Long tenantId) {
        return policyRepository.findByTenantId(tenantId)
                .orElseGet(() -> SecurityPolicy.builder().tenantId(tenantId).build());
    }

    @Transactional
    public SecurityPolicy updatePolicy(Long tenantId, SecurityPolicyUpdateRequest request) {
        SecurityPolicy policy = policyRepository.findByTenantId(tenantId)
                .orElseGet(() -> {
                    SecurityPolicy p = SecurityPolicy.builder().tenantId(tenantId).build();
                    return policyRepository.save(p);
                });

        if (request.getMinPasswordLength() != null) policy.setMinPasswordLength(request.getMinPasswordLength());
        if (request.getRequireUppercase() != null) policy.setRequireUppercase(request.getRequireUppercase());
        if (request.getRequireLowercase() != null) policy.setRequireLowercase(request.getRequireLowercase());
        if (request.getRequireDigit() != null) policy.setRequireDigit(request.getRequireDigit());
        if (request.getRequireSpecialChar() != null) policy.setRequireSpecialChar(request.getRequireSpecialChar());
        if (request.getPasswordExpiryDays() != null) policy.setPasswordExpiryDays(request.getPasswordExpiryDays());
        if (request.getPasswordHistoryCount() != null) policy.setPasswordHistoryCount(request.getPasswordHistoryCount());
        if (request.getMaxLoginAttempts() != null) policy.setMaxLoginAttempts(request.getMaxLoginAttempts());
        if (request.getLockoutDurationMins() != null) policy.setLockoutDurationMins(request.getLockoutDurationMins());
        if (request.getSessionTimeoutMins() != null) policy.setSessionTimeoutMins(request.getSessionTimeoutMins());

        return policyRepository.save(policy);
    }

    public void validatePassword(String password, Long tenantId) {
        SecurityPolicy policy = getPolicy(tenantId);
        List<String> violations = new ArrayList<>();

        if (password.length() < policy.getMinPasswordLength()) {
            violations.add("Password must be at least " + policy.getMinPasswordLength() + " characters");
        }
        if (Boolean.TRUE.equals(policy.getRequireUppercase()) && !password.matches(".*[A-Z].*")) {
            violations.add("Password must contain at least one uppercase letter");
        }
        if (Boolean.TRUE.equals(policy.getRequireLowercase()) && !password.matches(".*[a-z].*")) {
            violations.add("Password must contain at least one lowercase letter");
        }
        if (Boolean.TRUE.equals(policy.getRequireDigit()) && !password.matches(".*\\d.*")) {
            violations.add("Password must contain at least one digit");
        }
        if (Boolean.TRUE.equals(policy.getRequireSpecialChar()) && !password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?].*")) {
            violations.add("Password must contain at least one special character");
        }

        if (!violations.isEmpty()) {
            throw new PlatformException(String.join("; ", violations),
                    HttpStatus.BAD_REQUEST, "PASSWORD_POLICY_VIOLATION");
        }
    }

    public boolean isAccountLocked(AclUser user) {
        if (user.getLockedUntil() == null) return false;
        if (Instant.now().isAfter(user.getLockedUntil())) {
            // Lock expired — will be reset on next successful login
            return false;
        }
        return true;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginAttempt(Long tenantId, String username, String ipAddress,
                                   String userAgent, boolean success, String failureReason) {
        LoginAttempt attempt = LoginAttempt.builder()
                .tenantId(tenantId)
                .username(username)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .success(success)
                .failureReason(failureReason)
                .attemptedAt(Instant.now())
                .build();
        loginAttemptRepository.save(attempt);
    }

    @Transactional
    public void handleFailedLogin(AclUser user, Long tenantId) {
        SecurityPolicy policy = getPolicy(tenantId);
        int newCount = user.getFailedLoginCount() + 1;
        user.setFailedLoginCount(newCount);

        if (newCount >= policy.getMaxLoginAttempts()) {
            Instant lockUntil = Instant.now().plus(policy.getLockoutDurationMins(), ChronoUnit.MINUTES);
            user.setLockedUntil(lockUntil);
            log.warn("Account locked: username={}, until={}", user.getUsername(), lockUntil);
        }
    }

    @Transactional
    public void handleSuccessfulLogin(AclUser user) {
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
    }

    public void checkPasswordHistory(Long userId, String newPassword, int historyCount) {
        if (historyCount <= 0) return;
        List<PasswordHistory> history = passwordHistoryRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, historyCount));
        for (PasswordHistory ph : history) {
            if (passwordEncoder.matches(newPassword, ph.getPasswordHash())) {
                throw new PlatformException(
                        "New password cannot be the same as any of the last " + historyCount + " passwords",
                        HttpStatus.BAD_REQUEST, "PASSWORD_REUSE");
            }
        }
    }

    @Transactional
    public void savePasswordHistory(Long tenantId, Long userId, String passwordHash) {
        PasswordHistory entry = PasswordHistory.builder()
                .tenantId(tenantId)
                .userId(userId)
                .passwordHash(passwordHash)
                .createdAt(Instant.now())
                .build();
        passwordHistoryRepository.save(entry);
    }

    public SecurityPolicyResponse toResponse(SecurityPolicy policy) {
        return SecurityPolicyResponse.builder()
                .id(policy.getId())
                .minPasswordLength(policy.getMinPasswordLength())
                .requireUppercase(policy.getRequireUppercase())
                .requireLowercase(policy.getRequireLowercase())
                .requireDigit(policy.getRequireDigit())
                .requireSpecialChar(policy.getRequireSpecialChar())
                .passwordExpiryDays(policy.getPasswordExpiryDays())
                .passwordHistoryCount(policy.getPasswordHistoryCount())
                .maxLoginAttempts(policy.getMaxLoginAttempts())
                .lockoutDurationMins(policy.getLockoutDurationMins())
                .sessionTimeoutMins(policy.getSessionTimeoutMins())
                .ipWhitelist(parseIpList(policy.getIpWhitelist()))
                .ipBlacklist(parseIpList(policy.getIpBlacklist()))
                .build();
    }

    private List<String> parseIpList(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper()
                    .readValue(json, new com.fasterxml.jackson.core.type.TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse IP list: {}", e.getMessage());
            return List.of();
        }
    }
}
