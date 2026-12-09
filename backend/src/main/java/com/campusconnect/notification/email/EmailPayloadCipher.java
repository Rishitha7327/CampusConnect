package com.campusconnect.notification.email;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local-no-mail")
public class EmailPayloadCipher {

    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ObjectMapper objectMapper;
    private final SecretKeySpec key;

    public EmailPayloadCipher(
            ObjectMapper objectMapper,
            @Value("${campusconnect.email.outbox.encryption-key:}") String encodedKey) {
        this.objectMapper = objectMapper;
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(encodedKey);
        } catch (IllegalArgumentException exception) {
            throw invalidKey();
        }
        if (keyBytes.length != 32) {
            throw invalidKey();
        }
        this.key = new SecretKeySpec(keyBytes, "AES");
    }

    EncryptedEmailPayload encrypt(EmailPayload payload) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            SECURE_RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(objectMapper.writeValueAsBytes(payload));
            return new EncryptedEmailPayload(nonce, ciphertext);
        } catch (GeneralSecurityException | JacksonException exception) {
            throw new EmailPayloadException("Email outbox payload encryption failed.", exception);
        }
    }

    EmailPayload decrypt(EncryptedEmailPayload payload) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    new GCMParameterSpec(TAG_BITS, payload.nonce()));
            return objectMapper.readValue(cipher.doFinal(payload.ciphertext()), EmailPayload.class);
        } catch (GeneralSecurityException | JacksonException exception) {
            throw new EmailPayloadException("Email outbox payload decryption failed.", exception);
        }
    }

    private IllegalStateException invalidKey() {
        return new IllegalStateException(
                "CAMPUSCONNECT_EMAIL_OUTBOX_ENCRYPTION_KEY must be Base64 for exactly 32 random bytes.");
    }
}
