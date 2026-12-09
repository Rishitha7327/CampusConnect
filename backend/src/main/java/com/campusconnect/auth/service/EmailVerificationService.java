package com.campusconnect.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.entity.UserToken;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.auth.port.verification.VerificationEmailPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.repository.UserTokenRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.TokenType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailVerificationService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(24);

    private final UserTokenRepository userTokenRepository;
    private final UserRepository userRepository;
    private final VerificationEmailPort verificationEmailPort;
    private final AccountNotificationPort accountNotificationPort;
    private final Clock clock;

    @Autowired
    public EmailVerificationService(
            UserTokenRepository userTokenRepository,
            UserRepository userRepository,
            VerificationEmailPort verificationEmailPort,
            AccountNotificationPort accountNotificationPort) {
        this(
                userTokenRepository,
                userRepository,
                verificationEmailPort,
                accountNotificationPort,
                Clock.systemUTC());
    }

    EmailVerificationService(
            UserTokenRepository userTokenRepository,
            UserRepository userRepository,
            VerificationEmailPort verificationEmailPort,
            AccountNotificationPort accountNotificationPort,
            Clock clock) {
        this.userTokenRepository = Objects.requireNonNull(
                userTokenRepository, "userTokenRepository must not be null");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.verificationEmailPort = Objects.requireNonNull(
                verificationEmailPort, "verificationEmailPort must not be null");
        this.accountNotificationPort = Objects.requireNonNull(
                accountNotificationPort, "accountNotificationPort must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional
    public void sendVerificationEmail(User user) {
        Objects.requireNonNull(user, "user must not be null");
        User tokenOwner = userRepository.findByIdForUpdate(user.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                        "Cannot issue an email verification token for a missing user."));
        Instant issuedAt = clock.instant();
        LocalDateTime now = LocalDateTime.ofInstant(issuedAt, ZoneOffset.UTC);
        if (!EmailTokenRateLimiter.allows(
                userTokenRepository, tokenOwner.getUserId(), TokenType.EMAIL_VERIFICATION, issuedAt)) {
            return;
        }

        String rawToken = OneTimeToken.generate();
        userTokenRepository.invalidateUnusedTokens(
                tokenOwner.getUserId(), TokenType.EMAIL_VERIFICATION, now);
        userTokenRepository.save(new UserToken(
                tokenOwner,
                TokenType.EMAIL_VERIFICATION,
                OneTimeToken.hash(rawToken),
                now.plus(TOKEN_LIFETIME)));
        verificationEmailPort.sendVerificationEmail(
                tokenOwner.getEmail(), tokenOwner.getName(), rawToken);
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        if (!OneTimeToken.isValid(rawToken)) {
            throw invalidToken();
        }

        String tokenHash = OneTimeToken.hash(rawToken);
        UserToken token = userTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(this::invalidToken);
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC);
        if (token.getTokenType() != TokenType.EMAIL_VERIFICATION
                || token.getUsedAt() != null
                || !token.getExpiresAt().isAfter(now)
                || token.getUser().getEmailVerifiedAt() != null) {
            throw invalidToken();
        }

        User user = token.getUser();
        user.setEmailVerifiedAt(now);
        token.markUsed(now);
        userRepository.save(user);
        userTokenRepository.save(token);
        accountNotificationPort.emailVerified(user.getUserId());
    }

    private ApiException invalidToken() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_VERIFICATION_TOKEN",
                "The verification token is invalid or has expired.");
    }
}
