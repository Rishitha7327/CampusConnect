package com.campusconnect.messaging.dto;

import java.time.LocalDateTime;

public record ChatMessageResponse(
        Long messageId,
        Long senderId,
        Long recipientId,
        String body,
        String attachmentName,
        String attachmentMime,
        String attachmentBase64,
        boolean read,
        LocalDateTime readAt,
        LocalDateTime createdAt) {
}
