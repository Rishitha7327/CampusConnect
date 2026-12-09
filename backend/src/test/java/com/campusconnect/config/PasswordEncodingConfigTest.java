package com.campusconnect.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class PasswordEncodingConfigTest {

    private final BCryptPasswordEncoder passwordEncoder =
            new PasswordEncodingConfig().passwordEncoder();

    @Test
    void configuresBcryptWithStrengthTwelve() {
        assertThat(passwordEncoder.encode("unit-test-password"))
                .startsWith("$2a$12$");
    }

    @Test
    void encodedPasswordDiffersAndOnlyMatchesTheOriginal() {
        String rawPassword = "unit-test-password";

        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertThat(encodedPassword).isNotEqualTo(rawPassword);
        assertThat(passwordEncoder.matches(rawPassword, encodedPassword)).isTrue();
        assertThat(passwordEncoder.matches("different-password", encodedPassword)).isFalse();
    }
}
