package com.campusconnect.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SmtpProviderSmokeTestUrlTest {

    @Test
    void allowsExactlyLocalViteOrigin() {
        assertThat(SmtpProviderSmokeTestIT.validateFrontendBaseUrl("http://localhost:5173"))
                .isEqualTo("http://localhost:5173");
    }

    @Test
    void keepsHttpsRequirementForOtherFrontendUrls() {
        assertThat(SmtpProviderSmokeTestIT.validateFrontendBaseUrl("https://campus.example.test"))
                .isEqualTo("https://campus.example.test");

        assertThatThrownBy(() ->
                SmtpProviderSmokeTestIT.validateFrontendBaseUrl("http://localhost:5173/"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() ->
                SmtpProviderSmokeTestIT.validateFrontendBaseUrl("http://localhost:5174"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() ->
                SmtpProviderSmokeTestIT.validateFrontendBaseUrl("http://example.test"))
                .isInstanceOf(IllegalStateException.class);
    }
}
