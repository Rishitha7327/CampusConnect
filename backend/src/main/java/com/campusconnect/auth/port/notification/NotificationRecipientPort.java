package com.campusconnect.auth.port.notification;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public interface NotificationRecipientPort {

    Optional<NotificationRecipient> findRecipient(long userId);

    boolean exists(long userId);

    default Map<Long, NotificationRecipient> findRecipients(Collection<Long> userIds) {
        Map<Long, NotificationRecipient> recipients = new LinkedHashMap<>();
        for (Long userId : userIds) {
            findRecipient(userId).ifPresent(recipient -> recipients.put(userId, recipient));
        }
        return Map.copyOf(recipients);
    }
}
