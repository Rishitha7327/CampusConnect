package com.campusconnect.notification.dto;

import java.time.Instant;

import com.campusconnect.notification.port.events.NotificationKind;

public record NotificationResponse(
        long notificationId,
        String title,
        String message,
        NotificationKind type,
        String entityType,
        Long entityId,
        boolean read,
        Instant createdAt,
        Instant readAt,
        String actionUrl) {
}
