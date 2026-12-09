package com.campusconnect.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.entity.UserToken;
import com.campusconnect.auth.port.verification.PasswordResetEmailPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.repository.UserTokenRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.TokenType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final UserTokenRepository userTokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetEmailPort passwordResetEmailPort;
    private final Clock clock;

    @Autowired
    public PasswordRecoveryService(
            UserTokenRepository userTokenRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetEmailPort passwordResetEmailPort) {
        this(userTokenRepository, userRepository, passwordEncoder, passwordResetEmailPort, Clock.systemUTC());
    }

    PasswordRecoveryService(
            UserTokenRepository userTokenRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetEmailPort passwordResetEmailPort,
            Clock clock) {
        this.userTokenRepository = Objects.requireNonNull(
                userTokenRepository, "userTokenRepository must not be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder must not be null");
        this.passwordResetEmailPort = Objects.requireNonNull(
                passwordResetEmailPort, "passwordResetEmailPort must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional
    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            return;
        }

        User user = userRepository.findByEmailForUpdate(email.trim()).orElse(null);
        if (user == null || user.getEmailVerifiedAt() == null) {
            return;
        }

        Instant now = clock.instant();
        if (!EmailTokenRateLimiter.allows(
                userTokenRepository, user.getUserId(), TokenType.PASSWORD_RESET, now)) {
            return;
        }

        String rawToken = OneTimeToken.generate();
        LocalDateTime issuedAt = LocalDateTime.ofInstant(now, ZoneOffset.UTC);
        userTokenRepository.invalidateUnusedTokens(
                user.getUserId(), TokenType.PASSWORD_RESET, issuedAt);
        userTokenRepository.save(new UserToken(
                user,
                TokenType.PASSWORD_RESET,
                OneTimeToken.hash(rawToken),
                issuedAt.plus(TOKEN_LIFETIME)));

        try {
            passwordResetEmailPort.sendPasswordResetEmail(user.getEmail(), user.getName(), rawToken);
        } catch (MailException exception) {
            log.error(
                    "Password reset email delivery failed; exceptionType={}",
                    exception.getClass().getName());
        }
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (!OneTimeToken.isValid(rawToken)) {
            throw invalidToken();
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 12) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "PASSWORD_POLICY_VIOLATION",
                    "Password must contain at least 12 characters and cannot be blank.");
        }

        UserToken token = userTokenRepository.findByTokenHashForUpdate(OneTimeToken.hash(rawToken))
                .orElseThrow(this::invalidToken);
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        if (token.getTokenType() != TokenType.PASSWORD_RESET
                || token.getUsedAt() != null
                || !token.getExpiresAt().isAfter(now)
                || token.getUser().getEmailVerifiedAt() == null) {
            throw invalidToken();
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        token.markUsed(now);
        userRepository.save(user);
        userTokenRepository.save(token);
        userTokenRepository.invalidateUnusedTokens(
                user.getUserId(), TokenType.PASSWORD_RESET, now);
    }

    private ApiException invalidToken() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PASSWORD_RESET_TOKEN",
                "The password reset link is invalid or has expired.");
    }
}
