package com.campusconnect.notification.service;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.List;

import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import org.junit.jupiter.api.Test;

class AccountNotificationAdapterTest {

    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final AccountNotificationAdapter adapter = new AccountNotificationAdapter(notificationEventPort);

    @Test
    void registrationNotifiesTheNewUserAndOnlyTheProvidedAdministrators() {
        adapter.registrationCompleted(41L, "STUDENT", List.of(7L, 8L));

        verify(notificationEventPort).createAll(argThat(events ->
                events.size() == 3
                        && events.get(0).recipientUserId() == 41L
                        && events.get(1).recipientUserId() == 7L
                        && events.get(2).recipientUserId() == 8L
                        && events.get(1).emailTemplateType() == null));
    }

    @Test
    void statusNotificationsUseExistingApprovalAndRejectionTemplatesWithoutReasons() {
        LocalDateTime changedAt = LocalDateTime.parse("2026-03-04T05:06:07");

        adapter.accountStatusChanged(41L, "ACTIVE", "USER_APPROVED", changedAt);
        adapter.accountStatusChanged(42L, "REJECTED", "USER_REJECTED", changedAt);
        adapter.accountStatusChanged(43L, "ACTIVE", "USER_REACTIVATED", changedAt);

        verify(notificationEventPort).create(argThat(event ->
                event.recipientUserId() == 41L
                        && event.emailTemplateType() == NotificationEmailTemplate.ACCOUNT_APPROVAL));
        verify(notificationEventPort).create(argThat(event ->
                event.recipientUserId() == 42L
                        && event.emailTemplateType() == NotificationEmailTemplate.ACCOUNT_REJECTION
                        && !event.message().contains("reason")));
        verify(notificationEventPort).create(argThat(event ->
                event.recipientUserId() == 43L
                        && event.emailTemplateType() == null
                        && event.title().equals("Account access restored")));
    }
}
