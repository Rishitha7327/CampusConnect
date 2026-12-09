package com.campusconnect.notification.port.events;

import java.util.List;

public interface NotificationEventPort {

    void create(NotificationEvent event);

    default void createAll(List<NotificationEvent> events) {
        events.forEach(this::create);
    }
}
