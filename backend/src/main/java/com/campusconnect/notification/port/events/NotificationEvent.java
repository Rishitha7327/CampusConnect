package com.campusconnect.notification.port.events;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

public record NotificationEvent(
        String idempotencyKey,
        long recipientUserId,
        NotificationKind type,
        String title,
        String message,
        String entityType,
        Long entityId,
        String actionUrl,
        NotificationEmailTemplate emailTemplateType,
        String emailActionLabel,
        Map<String, String> emailDetails) {

    public NotificationEvent {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(message, "message must not be null");
        if (recipientUserId <= 0
                || idempotencyKey.isBlank()
                || idempotencyKey.length() > 256
                || title.isBlank()
                || title.length() > 200
                || message.isBlank()
                || message.length() > 1000
                || entityType != null && entityType.length() > 50
                || entityId != null && entityId <= 0
                || emailActionLabel != null && emailActionLabel.length() > 100) {
            throw new IllegalArgumentException("Notification event fields are invalid.");
        }
        validateActionUrl(actionUrl);
        emailDetails = emailDetails == null ? Map.of() : Map.copyOf(emailDetails);
        if (emailDetails.size() > 20) {
            throw new IllegalArgumentException("Notification email details exceed the supported limit.");
        }
    }

    private static void validateActionUrl(String actionUrl) {
        if (actionUrl == null || actionUrl.isBlank()) {
            return;
        }
        try {
            URI uri = URI.create(actionUrl);
            if (!actionUrl.startsWith("/")
                    || actionUrl.startsWith("//")
                    || actionUrl.indexOf('\r') >= 0
                    || actionUrl.indexOf('\n') >= 0
                    || actionUrl.indexOf('\\') >= 0
                    || uri.isAbsolute()
                    || uri.getRawAuthority() != null) {
                throw new IllegalArgumentException(
                        "Notification action URL must be a same-origin path.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Notification action URL must be a same-origin path.", exception);
        }
    }
}
