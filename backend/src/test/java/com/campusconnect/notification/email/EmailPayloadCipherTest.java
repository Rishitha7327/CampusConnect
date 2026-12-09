package com.campusconnect.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class EmailPayloadCipherTest {

    private static final String ENCODED_KEY =
            Base64.getEncoder().encodeToString(new byte[32]);

    private final EmailPayloadCipher cipher =
            new EmailPayloadCipher(new ObjectMapper(), ENCODED_KEY);

    @Test
    void encryptsSensitivePayloadAndCanDecryptIt() {
        EmailPayload payload = new EmailPayload(
                "student@example.test",
                "Test Student",
                "Verify account",
                "Use the link once.",
                "Verify",
                "https://campus.test/verify?token=one-time-token",
                Map.of());

        EncryptedEmailPayload encrypted = cipher.encrypt(payload);

        assertThat(new String(encrypted.ciphertext(), StandardCharsets.UTF_8))
                .doesNotContain("student@example.test", "one-time-token");
        assertThat(cipher.decrypt(encrypted)).isEqualTo(payload);
    }

    @Test
    void rejectsTamperedPayload() {
        EncryptedEmailPayload encrypted = cipher.encrypt(new EmailPayload(
                "student@example.test", "Student", "Title", "Message",
                "Open", "https://campus.test", Map.of()));
        byte[] ciphertext = encrypted.ciphertext();
        ciphertext[0] ^= 1;

        assertThatThrownBy(() -> cipher.decrypt(
                new EncryptedEmailPayload(encrypted.nonce(), ciphertext)))
                .isInstanceOf(EmailPayloadException.class);
    }

    @Test
    void requiresExactlyThirtyTwoKeyBytes() {
        String invalidKey = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> new EmailPayloadCipher(new ObjectMapper(), invalidKey))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 random bytes");
    }
}
