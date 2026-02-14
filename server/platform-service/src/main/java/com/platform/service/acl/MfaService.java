package com.platform.service.acl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.common.constants.StatusConstants;
import com.platform.common.exception.EntityNotFoundException;
import com.platform.common.exception.PlatformException;
import com.platform.model.dto.acl.MfaSetupResponse;
import com.platform.model.entity.AclUser;
import com.platform.repository.acl.AclUserRepository;
import dev.samstevens.totp.code.*;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class MfaService {

    private final AclUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    private static final SecretGenerator SECRET_GENERATOR = new DefaultSecretGenerator(32);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String ISSUER = "UniversalSaaSPlatform";

    public MfaSetupResponse setupMfa(Long userId, Long tenantId) {
        AclUser user = loadUser(userId, tenantId);

        if (Boolean.TRUE.equals(user.getMfaEnabled())) {
            throw new PlatformException("MFA is already enabled", HttpStatus.BAD_REQUEST, "MFA_ALREADY_ENABLED");
        }

        // Generate TOTP secret
        String secret = SECRET_GENERATOR.generate();
        user.setMfaSecret(secret);
        userRepository.save(user);

        // Generate QR code URI
        String qrUri = String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=6&period=30",
                ISSUER, user.getUsername(), secret, ISSUER);

        // Generate backup codes
        List<String> plainCodes = generateBackupCodes(10);

        log.info("MFA setup initiated for user: id={}", userId);

        return MfaSetupResponse.builder()
                .secret(secret)
                .qrCodeUri(qrUri)
                .backupCodes(plainCodes)
                .build();
    }

    public void enableMfa(Long userId, Long tenantId, String code) {
        AclUser user = loadUser(userId, tenantId);

        if (user.getMfaSecret() == null) {
            throw new PlatformException("MFA setup not initiated. Call setup first.",
                    HttpStatus.BAD_REQUEST, "MFA_NOT_SETUP");
        }

        if (!verifyTotpCode(user.getMfaSecret(), code)) {
            throw new PlatformException("Invalid TOTP code", HttpStatus.BAD_REQUEST, "INVALID_TOTP_CODE");
        }

        // Generate and store backup codes
        List<String> plainCodes = generateBackupCodes(10);
        List<String> hashedCodes = plainCodes.stream()
                .map(passwordEncoder::encode)
                .toList();
        user.setMfaBackupCodes(toJson(hashedCodes));
        user.setMfaEnabled(true);
        userRepository.save(user);

        log.info("MFA enabled for user: id={}", userId);
    }

    public void disableMfa(Long userId, Long tenantId, String code) {
        AclUser user = loadUser(userId, tenantId);

        if (!Boolean.TRUE.equals(user.getMfaEnabled())) {
            throw new PlatformException("MFA is not enabled", HttpStatus.BAD_REQUEST, "MFA_NOT_ENABLED");
        }

        if (!verifyTotpCode(user.getMfaSecret(), code)) {
            throw new PlatformException("Invalid TOTP code", HttpStatus.BAD_REQUEST, "INVALID_TOTP_CODE");
        }

        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        user.setMfaBackupCodes(null);
        userRepository.save(user);

        log.info("MFA disabled for user: id={}", userId);
    }

    public List<String> regenerateBackupCodes(Long userId, Long tenantId, String code) {
        AclUser user = loadUser(userId, tenantId);

        if (!Boolean.TRUE.equals(user.getMfaEnabled())) {
            throw new PlatformException("MFA is not enabled", HttpStatus.BAD_REQUEST, "MFA_NOT_ENABLED");
        }

        if (!verifyTotpCode(user.getMfaSecret(), code)) {
            throw new PlatformException("Invalid TOTP code", HttpStatus.BAD_REQUEST, "INVALID_TOTP_CODE");
        }

        List<String> plainCodes = generateBackupCodes(10);
        List<String> hashedCodes = plainCodes.stream()
                .map(passwordEncoder::encode)
                .toList();
        user.setMfaBackupCodes(toJson(hashedCodes));
        userRepository.save(user);

        log.info("Backup codes regenerated for user: id={}", userId);
        return plainCodes;
    }

    public boolean verifyTotp(Long userId, Long tenantId, String code) {
        AclUser user = loadUser(userId, tenantId);
        if (user.getMfaSecret() == null) return false;
        return verifyTotpCode(user.getMfaSecret(), code);
    }

    public boolean verifyBackupCode(Long userId, Long tenantId, String code) {
        AclUser user = loadUser(userId, tenantId);
        if (user.getMfaBackupCodes() == null) return false;

        List<String> hashedCodes = fromJson(user.getMfaBackupCodes());
        for (int i = 0; i < hashedCodes.size(); i++) {
            if (passwordEncoder.matches(code, hashedCodes.get(i))) {
                // Remove used code
                List<String> remaining = new ArrayList<>(hashedCodes);
                remaining.remove(i);
                user.setMfaBackupCodes(toJson(remaining));
                userRepository.save(user);
                log.info("Backup code used for user: id={}", userId);
                return true;
            }
        }
        return false;
    }

    private boolean verifyTotpCode(String secret, String code) {
        TimeProvider timeProvider = new SystemTimeProvider();
        CodeGenerator codeGenerator = new DefaultCodeGenerator(HashingAlgorithm.SHA1, 6);
        CodeVerifier verifier = new DefaultCodeVerifier(codeGenerator, timeProvider);
        return verifier.isValidCode(secret, code);
    }

    private List<String> generateBackupCodes(int count) {
        List<String> codes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < 8; j++) {
                sb.append(SECURE_RANDOM.nextInt(10));
            }
            codes.add(sb.toString());
        }
        return codes;
    }

    private AclUser loadUser(Long userId, Long tenantId) {
        return userRepository.findByIdAndTenantIdAndStatusNot(userId, tenantId, StatusConstants.DELETED)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
    }

    private String toJson(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize backup codes", e);
        }
    }

    private List<String> fromJson(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }
}
