package com.campusconnect.notification.email;

import java.util.Map;
import java.util.Objects;

public record EmailDeliveryRequest(
        String idempotencyKey,
        String recipientEmail,
        String recipientName,
        EmailTemplateType templateType,
        String title,
        String message,
        String actionLabel,
        String actionUrl,
        Map<String, String> details) {

    public EmailDeliveryRequest {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey must not be null");
        Objects.requireNonNull(recipientEmail, "recipientEmail must not be null");
        Objects.requireNonNull(recipientName, "recipientName must not be null");
        Objects.requireNonNull(templateType, "templateType must not be null");
        Objects.requireNonNull(title, "title must not be null");
        Objects.requireNonNull(message, "message must not be null");
        details = details == null ? Map.of() : Map.copyOf(details);
    }
}
