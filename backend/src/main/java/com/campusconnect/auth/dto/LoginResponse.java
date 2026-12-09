package com.campusconnect.auth.dto;

import java.time.Instant;

public record LoginResponse(
        Long userId,
        String name,
        String email,
        String role,
        String accessToken,
        String tokenType,
        Instant expiresAt) {
}
