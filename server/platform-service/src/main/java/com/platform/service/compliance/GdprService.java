package com.platform.service.compliance;

import com.platform.model.entity.AclUser;
import com.platform.model.enums.AuditAction;
import com.platform.model.enums.AuditCategory;
import com.platform.repository.acl.AclUserRepository;
import com.platform.repository.audit.AuditLogRepository;
import com.platform.service.audit.AuditEntry;
import com.platform.service.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GdprService {

    private final AclUserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public Map<String, Object> exportUserData(Long userId, Long tenantId) {
        Map<String, Object> export = new LinkedHashMap<>();

        // User profile
        userRepository.findById(userId).ifPresent(user -> {
            Map<String, Object> profile = new LinkedHashMap<>();
            profile.put("id", user.getId());
            profile.put("username", user.getUsername());
            profile.put("email", user.getEmail());
            profile.put("firstName", user.getFirstName());
            profile.put("lastName", user.getLastName());
            profile.put("phone", user.getPhone());
            profile.put("createdAt", user.getCreatedAt() != null ? user.getCreatedAt().toString() : null);
            export.put("profile", profile);
        });

        // Audit trail for this user
        long auditCount = auditLogRepository.countByTenantIdAndUserIdAndActionAndCreatedAtAfter(
                tenantId, userId, null, Instant.EPOCH);
        export.put("auditEntryCount", auditCount);

        export.put("exportedAt", Instant.now().toString());
        export.put("tenantId", tenantId);

        // Log the export action
        auditService.log(AuditEntry.builder()
                .action(AuditAction.GDPR_DATA_EXPORT.name())
                .category(AuditCategory.GDPR.name())
                .resourceType("USER")
                .resourceId(String.valueOf(userId))
                .description("GDPR data export for user " + userId)
                .build());

        return export;
    }

    @Transactional
    public Map<String, Object> eraseUserData(Long userId, Long tenantId) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);

        // 1. Anonymize user record
        Optional<AclUser> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            AclUser user = userOpt.get();
            String hash = generateHash(user.getUsername());
            user.setUsername("DELETED_" + hash);
            user.setEmail("deleted_" + hash + "@anonymized.local");
            user.setFirstName(null);
            user.setLastName(null);
            user.setPhone(null);
            user.setAvatarUrl(null);
            user.setPasswordHash(null);
            user.setMfaSecret(null);
            user.setMfaBackupCodes(null);
            user.setStatus("DELETED");
            userRepository.save(user);
            result.put("userAnonymized", true);
        } else {
            result.put("userAnonymized", false);
        }

        // 2. Anonymize audit log entries for this user
        int anonymizedAuditEntries = auditLogRepository.anonymizeByUser(tenantId, userId);
        result.put("anonymizedAuditEntries", anonymizedAuditEntries);

        result.put("erasedAt", Instant.now().toString());

        // 3. Log the erasure action (this entry is kept as immutable proof)
        auditService.log(AuditEntry.builder()
                .tenantId(tenantId)
                .action(AuditAction.GDPR_DATA_ERASURE.name())
                .category(AuditCategory.GDPR.name())
                .resourceType("USER")
                .resourceId(String.valueOf(userId))
                .description("GDPR data erasure for user " + userId)
                .build());

        return result;
    }

    private String generateHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            return HexFormat.of().formatHex(hash).substring(0, 12);
        } catch (Exception e) {
            return UUID.randomUUID().toString().substring(0, 12);
        }
    }
}
