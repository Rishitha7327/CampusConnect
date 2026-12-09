package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.entity.UserToken;
import com.campusconnect.auth.port.verification.PasswordResetEmailPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.repository.UserTokenRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.reference.enums.TokenType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class PasswordRecoveryServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-15T00:00:00Z");
    private static final String RAW_TOKEN = "B".repeat(43);
    private static final String NEW_PASSWORD = "new-password-with-12";
    private static final String HASHED_PASSWORD = "$2a$12$updated-password-hash";

    private final UserTokenRepository userTokenRepository = mock(UserTokenRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final PasswordResetEmailPort emailPort = mock(PasswordResetEmailPort.class);
    private final PasswordRecoveryService service = new PasswordRecoveryService(
            userTokenRepository,
            userRepository,
            passwordEncoder,
            emailPort,
            Clock.fixed(NOW, ZoneOffset.UTC));

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(
                "Test Student", "student@example.test", "existing-password-hash",
                Role.STUDENT, AccountStatus.PENDING);
        ReflectionTestUtils.setField(user, "userId", 42L);
        user.setEmailVerifiedAt(LocalDateTime.ofInstant(NOW.minusSeconds(60), ZoneOffset.UTC));
        when(userRepository.findByEmailForUpdate(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn(HASHED_PASSWORD);
    }

    @Test
    void issuesHashedOneHourTokenOnlyForVerifiedAccounts() throws Exception {
        when(userTokenRepository.countTokensCreatedSince(
                eq(42L), eq(TokenType.PASSWORD_RESET), any(Instant.class))).thenReturn(0L);

        service.requestPasswordReset(user.getEmail());

        ArgumentCaptor<UserToken> tokenCaptor = ArgumentCaptor.forClass(UserToken.class);
        verify(userTokenRepository).save(tokenCaptor.capture());
        UserToken savedToken = tokenCaptor.getValue();
        assertThat(savedToken.getTokenType()).isEqualTo(TokenType.PASSWORD_RESET);
        assertThat(savedToken.getExpiresAt()).isEqualTo(
                LocalDateTime.ofInstant(NOW.plusSeconds(3600), ZoneOffset.UTC));
        assertThat(savedToken.getTokenHash()).isEqualTo(sha256(capturedRawToken()));
        assertThat(savedToken.getTokenHash()).hasSize(64).matches("[a-f0-9]{64}");
        verify(userTokenRepository).invalidateUnusedTokens(
                42L, TokenType.PASSWORD_RESET,
                LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
    }

    @Test
    void doesNotSendOrPersistForUnknownEmail() {
        when(userRepository.findByEmailForUpdate("unknown@example.test")).thenReturn(Optional.empty());

        service.requestPasswordReset("unknown@example.test");

        verify(userTokenRepository, never()).save(any(UserToken.class));
        verify(emailPort, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void doesNotSendForUnverifiedAccount() {
        user.setEmailVerifiedAt(null);

        service.requestPasswordReset(user.getEmail());

        verify(userTokenRepository, never()).save(any(UserToken.class));
        verify(emailPort, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void rateLimitsPasswordResetMessagesPerRecipient() {
        when(userTokenRepository.countTokensCreatedSince(
                eq(42L), eq(TokenType.PASSWORD_RESET), any(Instant.class))).thenReturn(3L);

        service.requestPasswordReset(user.getEmail());

        verify(userTokenRepository, never()).save(any(UserToken.class));
        verify(userTokenRepository, never()).invalidateUnusedTokens(
                any(), any(), any());
        verify(emailPort, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void emailProviderFailureDoesNotRevealAccountExistence() {
        when(userTokenRepository.countTokensCreatedSince(
                eq(42L), eq(TokenType.PASSWORD_RESET), any(Instant.class))).thenReturn(0L);
        doThrow(new MailSendException("SMTP unavailable"))
                .when(emailPort).sendPasswordResetEmail(eq(user.getEmail()), eq(user.getName()), any());

        service.requestPasswordReset(user.getEmail());
    }

    @Test
    void resetsPasswordAndConsumesTokenOnce() {
        UserToken token = token(TokenType.PASSWORD_RESET, NOW.plusSeconds(60), null);
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token));

        service.resetPassword(RAW_TOKEN, NEW_PASSWORD);

        assertThat(user.getPasswordHash()).isEqualTo(HASHED_PASSWORD);
        assertThat(token.getUsedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        verify(passwordEncoder).encode(NEW_PASSWORD);
        verify(userRepository).save(user);
        verify(userTokenRepository).save(token);
        verify(userTokenRepository).invalidateUnusedTokens(
                42L, TokenType.PASSWORD_RESET,
                LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
    }

    @Test
    void rejectsExpiredUsedOrWrongTypeToken() {
        assertInvalidToken(token(TokenType.PASSWORD_RESET, NOW.minusSeconds(1), null));
        assertInvalidToken(token(
                TokenType.PASSWORD_RESET,
                NOW.plusSeconds(60),
                LocalDateTime.ofInstant(NOW.minusSeconds(1), ZoneOffset.UTC)));
        assertInvalidToken(token(TokenType.EMAIL_VERIFICATION, NOW.plusSeconds(60), null));
    }

    @Test
    void rejectsBlankTokensAndPasswordsShorterThanRegistrationPolicy() {
        assertThatThrownBy(() -> service.resetPassword(" ", NEW_PASSWORD))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.resetPassword("not-a-generated-token", NEW_PASSWORD))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getCode())
                        .isEqualTo("INVALID_PASSWORD_RESET_TOKEN"));
        assertThatThrownBy(() -> service.resetPassword(RAW_TOKEN, "short"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getCode())
                        .isEqualTo("PASSWORD_POLICY_VIOLATION"));
        verify(userTokenRepository, never()).findByTokenHashForUpdate(any());
    }

    private void assertInvalidToken(UserToken token) {
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token));
        assertThatThrownBy(() -> service.resetPassword(RAW_TOKEN, NEW_PASSWORD))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> assertThat(((ApiException) exception).getCode())
                        .isEqualTo("INVALID_PASSWORD_RESET_TOKEN"));
    }

    private UserToken token(TokenType type, Instant expiresAt, LocalDateTime usedAt) {
        UserToken token = new UserToken(
                user,
                type,
                sha256(RAW_TOKEN),
                LocalDateTime.ofInstant(expiresAt, ZoneOffset.UTC));
        if (usedAt != null) {
            token.markUsed(usedAt);
        }
        return token;
    }

    private String capturedRawToken() {
        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailPort).sendPasswordResetEmail(
                eq(user.getEmail()), eq(user.getName()), tokenCaptor.capture());
        return tokenCaptor.getValue();
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}
