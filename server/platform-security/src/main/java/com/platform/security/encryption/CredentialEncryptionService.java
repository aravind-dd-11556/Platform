package com.platform.security.encryption;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Service for encrypting and decrypting cloud provider credentials
 * Uses AES-256-GCM with tenant-specific key derivation for enhanced security
 *
 * Security Features:
 * - AES-256-GCM authenticated encryption (prevents tampering)
 * - Per-tenant key derivation (tenant key compromise doesn't affect other tenants)
 * - Random IV per encryption (no IV reuse)
 * - Key rotation support via keyVersion
 */
@Service
@Slf4j
public class CredentialEncryptionService {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128; // bits
    private static final int IV_LENGTH = 12; // 96 bits (recommended for GCM)
    private static final int KEY_LENGTH = 32; // 256 bits

    private final SecureRandom secureRandom = new SecureRandom();
    private final byte[] masterKey;

    /**
     * Initialize with master encryption key from environment
     * Master key should be 256-bit (32 bytes) hex string
     */
    public CredentialEncryptionService(
        @Value("${platform.security.master-encryption-key:CHANGE_ME_IN_PRODUCTION_32_BYTES}") String masterKeyHex
    ) {
        // Convert hex string to bytes, or use default for development
        if ("CHANGE_ME_IN_PRODUCTION_32_BYTES".equals(masterKeyHex)) {
            log.warn("⚠️  Using default encryption key - NOT SECURE FOR PRODUCTION!");
            log.warn("⚠️  Set platform.security.master-encryption-key in production environment");
            this.masterKey = masterKeyHex.getBytes(StandardCharsets.UTF_8);
        } else {
            this.masterKey = hexToBytes(masterKeyHex);
            if (this.masterKey.length != KEY_LENGTH) {
                throw new IllegalArgumentException(
                    "Master encryption key must be 256 bits (32 bytes). Got: " + this.masterKey.length + " bytes"
                );
            }
        }
    }

    /**
     * Encrypt plaintext credential for a specific tenant
     *
     * @param plaintext  The credential to encrypt (e.g., AWS secret key)
     * @param tenantId   Tenant ID for key derivation
     * @param keyVersion Key version for rotation support
     * @return Encrypted credential with IV and key version
     */
    public EncryptedCredential encrypt(String plaintext, Long tenantId, int keyVersion) {
        try {
            // Derive tenant-specific key
            SecretKey tenantKey = deriveTenantKey(tenantId, keyVersion);

            // Generate random IV (96 bits)
            byte[] iv = new byte[IV_LENGTH];
            secureRandom.nextBytes(iv);

            // Initialize cipher
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, tenantKey, parameterSpec);

            // Encrypt
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            // Encode to Base64 for storage
            String encryptedValueBase64 = Base64.getEncoder().encodeToString(ciphertext);
            String ivBase64 = Base64.getEncoder().encodeToString(iv);

            log.debug("Encrypted credential for tenant {} (keyVersion={})", tenantId, keyVersion);

            return new EncryptedCredential(encryptedValueBase64, ivBase64, keyVersion);

        } catch (Exception e) {
            log.error("Failed to encrypt credential for tenant {}", tenantId, e);
            throw new RuntimeException("Credential encryption failed", e);
        }
    }

    /**
     * Encrypt with default key version (1)
     */
    public EncryptedCredential encrypt(String plaintext, Long tenantId) {
        return encrypt(plaintext, tenantId, 1);
    }

    /**
     * Decrypt encrypted credential
     *
     * @param encryptedValueBase64 Base64-encoded ciphertext
     * @param ivBase64            Base64-encoded IV
     * @param tenantId            Tenant ID for key derivation
     * @param keyVersion          Key version used for encryption
     * @return Decrypted plaintext
     */
    public String decrypt(String encryptedValueBase64, String ivBase64, Long tenantId, int keyVersion) {
        try {
            // Derive tenant-specific key
            SecretKey tenantKey = deriveTenantKey(tenantId, keyVersion);

            // Decode from Base64
            byte[] ciphertext = Base64.getDecoder().decode(encryptedValueBase64);
            byte[] iv = Base64.getDecoder().decode(ivBase64);

            // Initialize cipher
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, tenantKey, parameterSpec);

            // Decrypt
            byte[] plaintext = cipher.doFinal(ciphertext);

            log.debug("Decrypted credential for tenant {} (keyVersion={})", tenantId, keyVersion);

            return new String(plaintext, StandardCharsets.UTF_8);

        } catch (Exception e) {
            log.error("Failed to decrypt credential for tenant {} (keyVersion={})", tenantId, keyVersion, e);
            throw new RuntimeException("Credential decryption failed", e);
        }
    }

    /**
     * Derive tenant-specific encryption key from master key
     * Formula: tenantKey = SHA-256(masterKey || tenantId || keyVersion)
     *
     * This ensures:
     * - Each tenant has a unique key
     * - Compromise of one tenant key doesn't affect others
     * - Key rotation is supported via keyVersion
     */
    private SecretKey deriveTenantKey(Long tenantId, int keyVersion) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Combine master key + tenant ID + key version
            digest.update(masterKey);
            digest.update(tenantId.toString().getBytes(StandardCharsets.UTF_8));
            digest.update(String.valueOf(keyVersion).getBytes(StandardCharsets.UTF_8));

            byte[] derivedKey = digest.digest();

            return new SecretKeySpec(derivedKey, ALGORITHM);

        } catch (Exception e) {
            log.error("Failed to derive tenant key for tenant {} (keyVersion={})", tenantId, keyVersion, e);
            throw new RuntimeException("Key derivation failed", e);
        }
    }

    /**
     * Convert hex string to byte array
     */
    private byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    /**
     * Result of encryption operation
     */
    @Data
    @AllArgsConstructor
    public static class EncryptedCredential {
        /**
         * Base64-encoded encrypted value
         */
        private String encryptedValue;

        /**
         * Base64-encoded initialization vector (IV)
         */
        private String iv;

        /**
         * Key version used for encryption
         */
        private int keyVersion;
    }
}
