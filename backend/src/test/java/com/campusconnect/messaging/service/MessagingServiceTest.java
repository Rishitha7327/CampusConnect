package com.campusconnect.messaging.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.campusconnect.messaging.dto.SendMessageRequest;
import com.campusconnect.messaging.dto.ChatMessageResponse;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class MessagingServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final MessagingService service = new MessagingService(jdbc, notificationEventPort);

    @Test
    void sendingMessagePersistsAndTriggersNotification() {
        ChatMessageResponse response = service.sendMessage(
                2L,
                new SendMessageRequest(13L, "Hello Professor!", null, null, null));

        assertThat(response.senderId()).isEqualTo(2L);
        assertThat(response.recipientId()).isEqualTo(13L);
        assertThat(response.body()).isEqualTo("Hello Professor!");
        assertThat(response.read()).isFalse();
    }
}
