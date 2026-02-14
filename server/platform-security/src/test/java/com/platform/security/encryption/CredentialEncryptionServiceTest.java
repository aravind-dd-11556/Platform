package com.platform.security.encryption;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for CredentialEncryptionService
 * Tests AES-256-GCM encryption/decryption with tenant-specific keys
 */
class CredentialEncryptionServiceTest {

    private CredentialEncryptionService encryptionService;
    private static final String TEST_MASTER_KEY = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"; // 64 hex chars = 32 bytes
    private static final Long TENANT_ID_1 = 1L;
    private static final Long TENANT_ID_2 = 2L;

    @BeforeEach
    void setUp() {
        encryptionService = new CredentialEncryptionService(TEST_MASTER_KEY);
    }

    @Test
    void testEncryptAndDecrypt_Success() {
        // Given
        String plaintext = "my-secret-api-key-12345";

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        String decrypted = encryptionService.decrypt(
            encrypted.getEncryptedValue(),
            encrypted.getIv(),
            TENANT_ID_1,
            encrypted.getKeyVersion()
        );

        // Then
        assertNotNull(encrypted.getEncryptedValue());
        assertNotNull(encrypted.getIv());
        assertEquals(1, encrypted.getKeyVersion());
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptedValueIsDifferentFromPlaintext() {
        // Given
        String plaintext = "my-secret-password";

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);

        // Then
        assertNotEquals(plaintext, encrypted.getEncryptedValue());
        assertTrue(encrypted.getEncryptedValue().length() > plaintext.length());
    }

    @Test
    void testDifferentTenantsProduceDifferentEncryptions() {
        // Given
        String plaintext = "same-secret-for-both-tenants";

        // When
        CredentialEncryptionService.EncryptedCredential tenant1Encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        CredentialEncryptionService.EncryptedCredential tenant2Encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_2);

        // Then - encrypted values should be different due to tenant-specific keys
        assertNotEquals(tenant1Encrypted.getEncryptedValue(), tenant2Encrypted.getEncryptedValue());
    }

    @Test
    void testCannotDecryptWithWrongTenantId() {
        // Given
        String plaintext = "tenant-specific-secret";
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);

        // When/Then - attempting to decrypt with wrong tenant ID should fail
        assertThrows(RuntimeException.class, () ->
            encryptionService.decrypt(
                encrypted.getEncryptedValue(),
                encrypted.getIv(),
                TENANT_ID_2, // Wrong tenant ID
                encrypted.getKeyVersion()
            )
        );
    }

    @Test
    void testMultipleEncryptionsProduceDifferentIVs() {
        // Given
        String plaintext = "same-plaintext";

        // When - encrypt same plaintext twice
        CredentialEncryptionService.EncryptedCredential encrypted1 =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        CredentialEncryptionService.EncryptedCredential encrypted2 =
            encryptionService.encrypt(plaintext, TENANT_ID_1);

        // Then - IVs should be different (random)
        assertNotEquals(encrypted1.getIv(), encrypted2.getIv());
        // But both should decrypt to same plaintext
        String decrypted1 = encryptionService.decrypt(
            encrypted1.getEncryptedValue(), encrypted1.getIv(), TENANT_ID_1, 1
        );
        String decrypted2 = encryptionService.decrypt(
            encrypted2.getEncryptedValue(), encrypted2.getIv(), TENANT_ID_1, 1
        );
        assertEquals(plaintext, decrypted1);
        assertEquals(plaintext, decrypted2);
    }

    @Test
    void testEncryptWithDifferentKeyVersions() {
        // Given
        String plaintext = "secret-with-key-rotation";

        // When
        CredentialEncryptionService.EncryptedCredential v1 =
            encryptionService.encrypt(plaintext, TENANT_ID_1, 1);
        CredentialEncryptionService.EncryptedCredential v2 =
            encryptionService.encrypt(plaintext, TENANT_ID_1, 2);

        // Then
        assertEquals(1, v1.getKeyVersion());
        assertEquals(2, v2.getKeyVersion());
        assertNotEquals(v1.getEncryptedValue(), v2.getEncryptedValue());

        // Both should decrypt correctly with their respective key versions
        String decrypted1 = encryptionService.decrypt(
            v1.getEncryptedValue(), v1.getIv(), TENANT_ID_1, 1
        );
        String decrypted2 = encryptionService.decrypt(
            v2.getEncryptedValue(), v2.getIv(), TENANT_ID_1, 2
        );
        assertEquals(plaintext, decrypted1);
        assertEquals(plaintext, decrypted2);
    }

    @Test
    void testEncryptEmptyString() {
        // Given
        String plaintext = "";

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        String decrypted = encryptionService.decrypt(
            encrypted.getEncryptedValue(), encrypted.getIv(), TENANT_ID_1, 1
        );

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptLongString() {
        // Given
        String plaintext = "a".repeat(10000); // 10KB string

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        String decrypted = encryptionService.decrypt(
            encrypted.getEncryptedValue(), encrypted.getIv(), TENANT_ID_1, 1
        );

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testDecryptWithInvalidBase64ThrowsException() {
        // Given
        String invalidBase64 = "this-is-not-valid-base64!!!";

        // When/Then
        assertThrows(RuntimeException.class, () ->
            encryptionService.decrypt(invalidBase64, "validIV", TENANT_ID_1, 1)
        );
    }

    @Test
    void testEncryptSpecialCharacters() {
        // Given
        String plaintext = "secret@#$%^&*(){}[]|\\:;\"'<>,.?/~`";

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        String decrypted = encryptionService.decrypt(
            encrypted.getEncryptedValue(), encrypted.getIv(), TENANT_ID_1, 1
        );

        // Then
        assertEquals(plaintext, decrypted);
    }

    @Test
    void testEncryptUnicodeCharacters() {
        // Given
        String plaintext = "секрет密码سر🔐🛡️";

        // When
        CredentialEncryptionService.EncryptedCredential encrypted =
            encryptionService.encrypt(plaintext, TENANT_ID_1);
        String decrypted = encryptionService.decrypt(
            encrypted.getEncryptedValue(), encrypted.getIv(), TENANT_ID_1, 1
        );

        // Then
        assertEquals(plaintext, decrypted);
    }
}
