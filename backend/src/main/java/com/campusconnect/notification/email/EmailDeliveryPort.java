package com.campusconnect.notification.email;

import java.util.List;

public interface EmailDeliveryPort {

    void enqueue(EmailDeliveryRequest request);

    default void enqueueAll(List<EmailDeliveryRequest> requests) {
        requests.forEach(this::enqueue);
    }
}
