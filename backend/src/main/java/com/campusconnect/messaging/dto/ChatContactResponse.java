package com.campusconnect.messaging.dto;

import java.time.LocalDateTime;

public record ChatContactResponse(
        Long userId,
        String name,
        String role,
        boolean online,
        long unreadCount,
        LocalDateTime lastSeenAt) {
}
