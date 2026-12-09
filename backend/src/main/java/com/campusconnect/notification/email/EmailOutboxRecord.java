package com.campusconnect.notification.email;

record EmailOutboxRecord(
        long eventId,
        String recipientReference,
        EmailTemplateType templateType,
        EncryptedEmailPayload payload,
        int attemptCount) {
}
