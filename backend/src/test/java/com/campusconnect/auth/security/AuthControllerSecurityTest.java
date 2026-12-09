package com.campusconnect.auth.security;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import com.campusconnect.auth.controller.AuthController;
import com.campusconnect.auth.service.AuthService;
import com.campusconnect.auth.service.EmailVerificationService;
import com.campusconnect.auth.service.PasswordRecoveryService;
import com.campusconnect.auth.service.RegistrationService;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AuthController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    AuthControllerSecurityTest.TestBeans.class
})
class AuthControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmailVerificationService emailVerificationService;

    @Autowired
    private RegistrationService registrationService;

    @Autowired
    private PasswordRecoveryService passwordRecoveryService;

    @Test
    void emailVerificationEndpointIsPublicAndReturnsStandardApiResponse() throws Exception {
        mockMvc.perform(get("/api/v1/auth/verify-email").param("token", "safe-url-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(
                        "Email verified. Your account is pending administrator approval."));

        verify(emailVerificationService).verifyEmail("safe-url-token");
    }

    @Test
    void resendVerificationEndpointIsPublicAndDoesNotConfirmAccountExistence() throws Exception {
        mockMvc.perform(post("/api/v1/auth/resend-verification")
                        .contentType("application/json")
                        .content("{\"email\":\"student@example.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(
                        "If an unverified account exists for this email, the verification request has been received."));

        verify(registrationService).resendVerification("student@example.test");
    }

    @Test
    void passwordResetRequestIsPublicAndDoesNotConfirmAccountExistence() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-reset-requests")
                        .contentType("application/json")
                        .content("{\"email\":\"student@example.test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(
                        "If an account exists for this email, password reset instructions will be sent."));

        verify(passwordRecoveryService).requestPasswordReset("student@example.test");
    }

    @Test
    void passwordResetEndpointIsPublic() throws Exception {
        mockMvc.perform(post("/api/v1/auth/password-resets")
                        .contentType("application/json")
                        .content("{\"token\":\"" + "A".repeat(43)
                                + "\",\"newPassword\":\"a-secure-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("Password updated successfully."));

        verify(passwordRecoveryService).resetPassword("A".repeat(43), "a-secure-password");
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        AuthService authService() {
            return mock(AuthService.class);
        }

        @Bean
        RegistrationService registrationService() {
            return mock(RegistrationService.class);
        }

        @Bean
        PasswordRecoveryService passwordRecoveryService() {
            return mock(PasswordRecoveryService.class);
        }

        @Bean
        EmailVerificationService emailVerificationService() {
            return mock(EmailVerificationService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "student@example.test")
                    .claim("role", "STUDENT")
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }
}
