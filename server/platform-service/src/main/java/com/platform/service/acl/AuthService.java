package com.platform.service.acl;

import com.platform.common.constants.StatusConstants;
import com.platform.common.constants.TenantConstants;
import com.platform.common.exception.DuplicateEntityException;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.*;
import com.platform.model.entity.AclRole;
import com.platform.model.entity.AclUser;
import com.platform.model.entity.SecurityPolicy;
import com.platform.repository.acl.AclRoleRepository;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.acl.AclUserRoleRepository;
import com.platform.model.entity.AclUserRole;
import com.platform.model.entity.AclUserRoleId;
import com.platform.model.enums.EventType;
import com.platform.security.jwt.JwtTokenProvider;
import com.platform.service.event.EventPublisherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AclUserRepository userRepository;
    private final AclRoleRepository roleRepository;
    private final AclUserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final SecurityPolicyService securityPolicyService;
    private final EventPublisherService eventPublisher;
    private final RefreshTokenService refreshTokenService;

    public AuthResponse login(LoginRequest request) {
        return login(request, null, null);
    }

    public AuthResponse login(LoginRequest request, String ipAddress, String userAgent) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;

        // 1. Load user first (before auth) to check lockout — try username then email
        AclUser user = userRepository
                .findByUsernameAndTenantIdAndStatusNot(request.getUsername(), tenantId, StatusConstants.DELETED)
                .or(() -> userRepository.findByEmailAndTenantIdAndStatusNot(request.getUsername(), tenantId, StatusConstants.DELETED))
                .orElse(null);

        // 2. Check lockout
        if (user != null && securityPolicyService.isAccountLocked(user)) {
            securityPolicyService.recordLoginAttempt(tenantId, request.getUsername(),
                    ipAddress, userAgent, false, "ACCOUNT_LOCKED");
            throw new PlatformException("Account is locked. Please try again later.",
                    HttpStatus.LOCKED, "ACCOUNT_LOCKED");
        }

        // 3. Authenticate
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (BadCredentialsException e) {
            // Record failed attempt and handle lockout
            if (user != null) {
                securityPolicyService.handleFailedLogin(user, tenantId);
                userRepository.save(user);
            }
            securityPolicyService.recordLoginAttempt(tenantId, request.getUsername(),
                    ipAddress, userAgent, false, "BAD_CREDENTIALS");
            throw new PlatformException("Invalid credentials",
                    HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS");
        }

        // 4. Auth succeeded — load user if not already loaded
        if (user == null) {
            user = userRepository
                    .findByUsernameAndTenantIdAndStatusNot(request.getUsername(), tenantId, StatusConstants.DELETED)
                    .or(() -> userRepository.findByEmailAndTenantIdAndStatusNot(request.getUsername(), tenantId, StatusConstants.DELETED))
                    .orElseThrow(() -> new PlatformException("Invalid credentials",
                            HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS"));
        }

        // 5. Handle successful login
        securityPolicyService.handleSuccessfulLogin(user);
        userRepository.save(user);
        securityPolicyService.recordLoginAttempt(tenantId, request.getUsername(),
                ipAddress, userAgent, true, null);

        // 6. Check MFA — if enabled, return challenge token instead of full JWT
        if (Boolean.TRUE.equals(user.getMfaEnabled())) {
            String mfaToken = tokenProvider.generateMfaChallengeToken(user.getId(), tenantId);
            log.info("MFA challenge issued for user: id={}, username={}", user.getId(), user.getUsername());
            return AuthResponse.builder()
                    .token(mfaToken)
                    .tokenType("Bearer")
                    .mfaRequired(true)
                    .user(mapToUserResponse(user))
                    .build();
        }

        // 7. Check password expiry
        boolean passwordExpired = isPasswordExpired(user, tenantId);

        // 8. Generate access token (limited if password expired)
        List<String> roleNames = user.getRoles().stream()
                .map(AclRole::getRoleName)
                .toList();
        List<Long> roleIds = user.getRoles().stream()
                .map(AclRole::getId)
                .toList();

        String token;
        if (passwordExpired) {
            token = tokenProvider.generatePasswordExpiredToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
            log.info("Password expired for user: id={}, issuing limited token", user.getId());
        } else {
            token = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
        }

        // 9. Create refresh token
        String refreshToken = refreshTokenService.createRefreshToken(user.getId(), tenantId);

        // 10. Calculate session expiry
        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        long sessionExpiresIn = policy.getSessionTimeoutMins() * 60L;

        log.info("User logged in: id={}, username={}", user.getId(), user.getUsername());
        eventPublisher.publishAuthEvent(EventType.USER_LOGIN, tenantId, user.getId(),
                user.getId(), null,
                java.util.Map.of("username", user.getUsername()));

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .refreshToken(refreshToken)
                .passwordExpired(passwordExpired)
                .sessionExpiresIn(sessionExpiresIn)
                .user(mapToUserResponse(user))
                .build();
    }

    public AuthResponse register(RegisterRequest request) {
        Long tenantId = TenantConstants.DEFAULT_TENANT_ID;

        if (userRepository.existsByUsernameAndTenantId(request.getUsername(), tenantId)) {
            throw new DuplicateEntityException("User", "username", request.getUsername());
        }
        if (userRepository.existsByEmailAndTenantId(request.getEmail(), tenantId)) {
            throw new DuplicateEntityException("User", "email", request.getEmail());
        }

        // Validate password against security policy
        securityPolicyService.validatePassword(request.getPassword(), tenantId);

        AclUser user = AclUser.builder()
                .tenantId(tenantId)
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .passwordChangedAt(Instant.now())
                .status(StatusConstants.ACTIVE)
                .build();

        AclUser saved = userRepository.save(user);

        // Save initial password to history
        securityPolicyService.savePasswordHistory(tenantId, saved.getId(), saved.getPasswordHash());

        AclRole userRole = roleRepository
                .findByRoleNameAndTenantIdAndStatusNot("USER", tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("Default USER role not found"));

        AclUserRole userRoleEntry = AclUserRole.builder()
                .id(new AclUserRoleId(saved.getId(), userRole.getId(), tenantId))
                .build();
        userRoleRepository.save(userRoleEntry);

        log.info("Registered user: id={}, username={}", saved.getId(), saved.getUsername());
        eventPublisher.publishAuthEvent(EventType.USER_REGISTERED, tenantId, saved.getId(),
                saved.getId(), null,
                java.util.Map.of("username", saved.getUsername(), "email", saved.getEmail()));

        List<String> roleNames = List.of(userRole.getRoleName());
        List<Long> roleIds = List.of(userRole.getId());
        String token = tokenProvider.generateToken(saved.getId(), saved.getUsername(), tenantId, roleNames, roleIds);
        String refreshToken = refreshTokenService.createRefreshToken(saved.getId(), tenantId);

        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        long sessionExpiresIn = policy.getSessionTimeoutMins() * 60L;

        // Reload user with roles populated via @ManyToMany
        AclUser reloaded = userRepository.findByIdAndTenantIdAndStatusNot(saved.getId(), tenantId, StatusConstants.DELETED)
                .orElse(saved);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .refreshToken(refreshToken)
                .sessionExpiresIn(sessionExpiresIn)
                .user(mapToUserResponse(reloaded))
                .build();
    }

    public AuthResponse verifyMfaAndLogin(String mfaToken, String code) {
        // 1. Validate MFA challenge token
        if (!tokenProvider.validateToken(mfaToken) || !tokenProvider.isMfaChallengeToken(mfaToken)) {
            throw new PlatformException("Invalid or expired MFA token",
                    HttpStatus.UNAUTHORIZED, "INVALID_MFA_TOKEN");
        }

        Long userId = tokenProvider.getUserId(mfaToken);
        Long tenantId = tokenProvider.getTenantId(mfaToken);

        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("User not found",
                        HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND"));

        // 2. Verify TOTP or backup code
        boolean verified = verifyTotpCode(user.getMfaSecret(), code);
        if (!verified) {
            verified = verifyBackupCode(user, code);
        }
        if (!verified) {
            throw new PlatformException("Invalid MFA code",
                    HttpStatus.UNAUTHORIZED, "INVALID_MFA_CODE");
        }

        // 3. Check password expiry
        boolean passwordExpired = isPasswordExpired(user, tenantId);

        // 4. Generate access token
        List<String> roleNames = user.getRoles().stream()
                .map(AclRole::getRoleName)
                .toList();
        List<Long> roleIds = user.getRoles().stream()
                .map(AclRole::getId)
                .toList();

        String token;
        if (passwordExpired) {
            token = tokenProvider.generatePasswordExpiredToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
        } else {
            token = tokenProvider.generateToken(user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
        }

        // 5. Create refresh token
        String refreshToken = refreshTokenService.createRefreshToken(user.getId(), tenantId);

        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        long sessionExpiresIn = policy.getSessionTimeoutMins() * 60L;

        log.info("MFA verified, user logged in: id={}, username={}", user.getId(), user.getUsername());

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .refreshToken(refreshToken)
                .passwordExpired(passwordExpired)
                .sessionExpiresIn(sessionExpiresIn)
                .user(mapToUserResponse(user))
                .build();
    }

    private boolean verifyTotpCode(String secret, String code) {
        if (secret == null || code == null) return false;
        dev.samstevens.totp.time.TimeProvider timeProvider = new dev.samstevens.totp.time.SystemTimeProvider();
        dev.samstevens.totp.code.CodeGenerator codeGenerator =
                new dev.samstevens.totp.code.DefaultCodeGenerator(dev.samstevens.totp.code.HashingAlgorithm.SHA1, 6);
        dev.samstevens.totp.code.CodeVerifier verifier =
                new dev.samstevens.totp.code.DefaultCodeVerifier(codeGenerator, timeProvider);
        return verifier.isValidCode(secret, code);
    }

    private boolean verifyBackupCode(AclUser user, String code) {
        if (user.getMfaBackupCodes() == null) return false;
        try {
            com.fasterxml.jackson.core.type.TypeReference<List<String>> typeRef = new com.fasterxml.jackson.core.type.TypeReference<>() {};
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            List<String> hashedCodes = mapper.readValue(user.getMfaBackupCodes(), typeRef);
            for (int i = 0; i < hashedCodes.size(); i++) {
                if (passwordEncoder.matches(code, hashedCodes.get(i))) {
                    java.util.ArrayList<String> remaining = new java.util.ArrayList<>(hashedCodes);
                    remaining.remove(i);
                    user.setMfaBackupCodes(mapper.writeValueAsString(remaining));
                    userRepository.save(user);
                    log.info("Backup code used during MFA verify for user: id={}", user.getId());
                    return true;
                }
            }
        } catch (Exception e) {
            log.warn("Error verifying backup code: {}", e.getMessage());
        }
        return false;
    }

    public void changePassword(Long userId, Long tenantId, ChangePasswordRequest request) {
        AclUser user = userRepository
                .findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        // Verify old password
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new PlatformException("Current password is incorrect",
                    HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD");
        }

        // Validate new password against policy
        securityPolicyService.validatePassword(request.getNewPassword(), tenantId);

        // Check password history
        var policy = securityPolicyService.getPolicy(tenantId);
        securityPolicyService.checkPasswordHistory(userId, request.getNewPassword(), policy.getPasswordHistoryCount());

        // Save old password to history before changing
        securityPolicyService.savePasswordHistory(tenantId, userId, user.getPasswordHash());

        // Update password
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(Instant.now());
        userRepository.save(user);

        // Revoke all refresh tokens (forces re-login on all devices)
        refreshTokenService.revokeAllUserTokens(userId, tenantId);

        log.info("Password changed for user: id={}", userId);
    }

    public AuthResponse refreshAccessToken(String rawRefreshToken) {
        RefreshTokenService.RefreshResult result = refreshTokenService.rotateRefreshToken(rawRefreshToken);

        Long userId = result.userId();
        Long tenantId = result.tenantId();

        AclUser user = userRepository.findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new PlatformException("User not found",
                        HttpStatus.UNAUTHORIZED, "USER_NOT_FOUND"));

        if (!StatusConstants.ACTIVE.equals(user.getStatus())) {
            refreshTokenService.revokeAllUserTokens(userId, tenantId);
            throw new PlatformException("Account is no longer active",
                    HttpStatus.UNAUTHORIZED, "ACCOUNT_INACTIVE");
        }

        boolean passwordExpired = isPasswordExpired(user, tenantId);

        List<String> roleNames = user.getRoles().stream().map(AclRole::getRoleName).toList();
        List<Long> roleIds = user.getRoles().stream().map(AclRole::getId).toList();

        String accessToken;
        if (passwordExpired) {
            accessToken = tokenProvider.generatePasswordExpiredToken(
                    user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
        } else {
            accessToken = tokenProvider.generateToken(
                    user.getId(), user.getUsername(), tenantId, roleNames, roleIds);
        }

        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        long sessionExpiresIn = policy.getSessionTimeoutMins() * 60L;

        return AuthResponse.builder()
                .token(accessToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getExpirationMs() / 1000)
                .refreshToken(result.newRefreshToken())
                .passwordExpired(passwordExpired)
                .sessionExpiresIn(sessionExpiresIn)
                .user(mapToUserResponse(user))
                .build();
    }

    public void logout(Long userId, Long tenantId) {
        refreshTokenService.revokeAllUserTokens(userId, tenantId);
        log.info("User logged out: userId={}", userId);
    }

    private boolean isPasswordExpired(AclUser user, Long tenantId) {
        SecurityPolicy policy = securityPolicyService.getPolicy(tenantId);
        if (policy.getPasswordExpiryDays() == null || policy.getPasswordExpiryDays() <= 0) {
            return false;
        }
        Instant passwordChangedAt = user.getPasswordChangedAt();
        if (passwordChangedAt == null) {
            return true; // never changed — treat as expired
        }
        Instant expiryDate = passwordChangedAt.plus(policy.getPasswordExpiryDays(), ChronoUnit.DAYS);
        return expiryDate.isBefore(Instant.now());
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId, Long tenantId) {
        AclUser user = userRepository
                .findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        return mapToUserResponse(user);
    }

    private UserResponse mapToUserResponse(AclUser user) {
        List<RoleResponse> roles = user.getRoles().stream()
                .map(role -> RoleResponse.builder()
                        .id(role.getId())
                        .roleName(role.getRoleName())
                        .description(role.getDescription())
                        .isSystemRole(role.getIsSystemRole())
                        .status(role.getStatus())
                        .build())
                .toList();

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phone(user.getPhone())
                .avatarUrl(user.getAvatarUrl())
                .locale(user.getLocale())
                .timezone(user.getTimezone())
                .lastLoginAt(user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : null)
                .status(user.getStatus())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().toString() : null)
                .roles(roles)
                .build();
    }
}
