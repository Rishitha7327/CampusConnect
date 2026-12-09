package com.campusconnect.auth.dto;

import java.time.Instant;
import java.time.LocalDateTime;

import com.campusconnect.auth.entity.User;

public record AdminUserResponse(
        Long userId,
        String name,
        String email,
        String phone,
        String role,
        String accountStatus,
        LocalDateTime emailVerifiedAt,
        LocalDateTime lastLoginAt,
        String statusReason,
        LocalDateTime statusChangedAt,
        Long statusChangedBy,
        Instant createdAt,
        Instant updatedAt) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.getAccountStatus().name(),
                user.getEmailVerifiedAt(),
                user.getLastLoginAt(),
                user.getStatusReason(),
                user.getStatusChangedAt(),
                user.getStatusChangedBy(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
