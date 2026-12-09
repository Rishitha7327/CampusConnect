package com.campusconnect.notification.email;

import java.util.Map;

record EmailPayload(
        String recipientEmail,
        String recipientName,
        String title,
        String message,
        String actionLabel,
        String actionUrl,
        Map<String, String> details) {
}
