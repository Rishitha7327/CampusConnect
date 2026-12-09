package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.entity.UserToken;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.auth.port.verification.VerificationEmailPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.repository.UserTokenRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.reference.enums.TokenType;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

class EmailVerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-15T00:00:00Z");
    private static final String RAW_TOKEN = "A".repeat(43);

    private final UserTokenRepository userTokenRepository = mock(UserTokenRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final VerificationEmailPort verificationEmailPort = mock(VerificationEmailPort.class);
    private final AccountNotificationPort accountNotificationPort = mock(AccountNotificationPort.class);
    private final EmailVerificationService service = new EmailVerificationService(
            userTokenRepository,
            userRepository,
            verificationEmailPort,
            accountNotificationPort,
            Clock.fixed(NOW, ZoneOffset.UTC));

    private User user;

    @BeforeEach
    void setUp() {
        user = new User("Test Student", "student@example.test", "password-hash",
                Role.STUDENT, AccountStatus.PENDING);
        ReflectionTestUtils.setField(user, "userId", 42L);
        when(userRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(user));
    }

    @Test
    void springUsesAutowiredConstructorWhenCreatingServiceBean() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getBeanFactory().registerSingleton("userTokenRepository", userTokenRepository);
            context.getBeanFactory().registerSingleton("userRepository", userRepository);
            context.getBeanFactory().registerSingleton("verificationEmailPort", verificationEmailPort);
            context.getBeanFactory().registerSingleton("accountNotificationPort", accountNotificationPort);
            context.register(EmailVerificationService.class);
            context.refresh();

            assertThat(context.getBean(EmailVerificationService.class)).isNotNull();
        }
    }

    @Test
    void issuesHashedOneTimeTokenAndSendsRawTokenOnlyToEmailService() throws Exception {
        when(userTokenRepository.save(any(UserToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userTokenRepository.countTokensCreatedSince(
                eq(42L), eq(TokenType.EMAIL_VERIFICATION), any()))
                .thenReturn(0L);

        service.sendVerificationEmail(user);

        verify(userTokenRepository).invalidateUnusedTokens(
                user.getUserId(), TokenType.EMAIL_VERIFICATION,
                LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        var savedToken = org.mockito.ArgumentCaptor.forClass(UserToken.class);
        verify(userTokenRepository).save(savedToken.capture());
        assertThat(savedToken.getValue().getUser()).isSameAs(user);
        assertThat(savedToken.getValue().getTokenType()).isEqualTo(TokenType.EMAIL_VERIFICATION);
        assertThat(savedToken.getValue().getExpiresAt()).isEqualTo(
                LocalDateTime.ofInstant(NOW, ZoneOffset.UTC).plusHours(24));
        assertThat(savedToken.getValue().getTokenHash())
                .hasSize(64)
                .matches("[a-f0-9]{64}");

        var rawToken = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(verificationEmailPort).sendVerificationEmail(
                eq(user.getEmail()), eq(user.getName()), rawToken.capture());
        assertThat(savedToken.getValue().getTokenHash()).isEqualTo(sha256(rawToken.getValue()));
        assertThat(savedToken.getValue().getTokenHash()).isNotEqualTo(rawToken.getValue());
    }

    @Test
    void rateLimitsRepeatedVerificationEmailsPerRecipient() {
        when(userTokenRepository.countTokensCreatedSince(
                eq(42L), eq(TokenType.EMAIL_VERIFICATION), any()))
                .thenReturn(3L);

        service.sendVerificationEmail(user);

        verify(userTokenRepository, never()).save(any(UserToken.class));
        verify(verificationEmailPort, never()).sendVerificationEmail(any(), any(), any());
    }

    @Test
    void verifiesValidTokenAndLeavesPendingStatusUnchanged() {
        UserToken token = token(TokenType.EMAIL_VERIFICATION, NOW.plusSeconds(60), null);
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token));

        service.verifyEmail(RAW_TOKEN);

        assertThat(user.getEmailVerifiedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(user.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
        assertThat(token.getUsedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        verify(userRepository).save(user);
        verify(userTokenRepository).save(token);
        verify(verificationEmailPort, never()).sendVerificationEmail(any(), any(), any());
        verify(accountNotificationPort).emailVerified(42L);
    }

    @Test
    void rejectsInvalidToken() {
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.empty());

        assertInvalidToken(() -> service.verifyEmail(RAW_TOKEN));
    }

    @Test
    void rejectsExpiredToken() {
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token(
                        TokenType.EMAIL_VERIFICATION, NOW.minusSeconds(1), null)));

        assertInvalidToken(() -> service.verifyEmail(RAW_TOKEN));
    }

    @Test
    void rejectsAlreadyUsedToken() {
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token(
                        TokenType.EMAIL_VERIFICATION, NOW.plusSeconds(60),
                        LocalDateTime.ofInstant(NOW.minusSeconds(1), ZoneOffset.UTC))));

        assertInvalidToken(() -> service.verifyEmail(RAW_TOKEN));
    }

    @Test
    void rejectsTokenOfWrongType() {
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN)))
                .thenReturn(Optional.of(token(TokenType.PASSWORD_RESET, NOW.plusSeconds(60), null)));

        assertInvalidToken(() -> service.verifyEmail(RAW_TOKEN));
    }

    @Test
    void rejectsBlankTokenWithoutQueryingRepository() {
        assertInvalidToken(() -> service.verifyEmail(" "));
        verify(userTokenRepository, never()).findByTokenHashForUpdate(any());
    }

    @Test
    void rejectsMalformedTokenWithoutQueryingRepository() {
        assertInvalidToken(() -> service.verifyEmail("not-a-generated-token"));
        verify(userTokenRepository, never()).findByTokenHashForUpdate(any());
    }

    @Test
    void concurrentConsumptionUsesTransactionalPessimisticTokenLock() throws Exception {
        UserToken token = token(TokenType.EMAIL_VERIFICATION, NOW.plusSeconds(60), null);
        ReentrantLock rowLock = new ReentrantLock();
        when(userTokenRepository.findByTokenHashForUpdate(sha256(RAW_TOKEN))).thenAnswer(invocation -> {
            rowLock.lock();
            if (token.getUsedAt() != null) {
                rowLock.unlock();
                return Optional.empty();
            }
            return Optional.of(token);
        });
        when(userTokenRepository.save(token)).thenAnswer(invocation -> {
            rowLock.unlock();
            return token;
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Boolean> first = executor.submit(() -> verifyAfter(start));
            Future<Boolean> second = executor.submit(() -> verifyAfter(start));
            start.countDown();

            assertThat((int) (first.get() ? 1 : 0) + (second.get() ? 1 : 0)).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }

        Method lockMethod = UserTokenRepository.class.getMethod("findByTokenHashForUpdate", String.class);
        assertThat(lockMethod.getAnnotation(Lock.class).value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
        assertThat(EmailVerificationService.class.getMethod("verifyEmail", String.class)
                .getAnnotation(Transactional.class)).isNotNull();
    }

    private boolean verifyAfter(CountDownLatch start) throws InterruptedException {
        start.await();
        try {
            service.verifyEmail(RAW_TOKEN);
            return true;
        } catch (ApiException exception) {
            return false;
        }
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

    private void assertInvalidToken(ThrowingCallable action) {
        assertThatThrownBy(action)
                .isInstanceOf(ApiException.class)
                .hasMessage("The verification token is invalid or has expired.");
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}
