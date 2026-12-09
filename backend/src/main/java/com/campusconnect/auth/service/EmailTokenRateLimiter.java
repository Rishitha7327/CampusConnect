package com.campusconnect.auth.service;

import java.time.Duration;
import java.time.Instant;

import com.campusconnect.auth.repository.UserTokenRepository;
import com.campusconnect.reference.enums.TokenType;

final class EmailTokenRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final long MAX_REQUESTS_PER_WINDOW = 3;

    private EmailTokenRateLimiter() {
    }

    static boolean allows(
            UserTokenRepository repository,
            Long userId,
            TokenType tokenType,
            Instant now) {
        return repository.countTokensCreatedSince(
                userId, tokenType, now.minus(WINDOW)) < MAX_REQUESTS_PER_WINDOW;
    }
}
