package com.campusconnect.notification.dto;

import java.util.List;

public record NotificationPageResponse(
        List<NotificationResponse> notifications,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public NotificationPageResponse {
        notifications = notifications == null ? List.of() : List.copyOf(notifications);
    }
}
