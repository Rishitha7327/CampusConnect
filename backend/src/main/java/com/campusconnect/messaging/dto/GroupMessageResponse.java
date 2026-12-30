package com.campusconnect.messaging.dto;

import java.time.LocalDateTime;

public record GroupMessageResponse(
        Long groupMessageId,
        Integer departmentId,
        Long senderId,
        String senderName,
        String senderRole,
        String body,
        boolean announcement,
        LocalDateTime createdAt) {
}
