package com.campusconnect.notification.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationKind;
import org.springframework.stereotype.Component;

@Component
public class AccountNotificationAdapter implements AccountNotificationPort {

    private final NotificationEventPort notificationEventPort;

    public AccountNotificationAdapter(NotificationEventPort notificationEventPort) {
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
    }

    @Override
    public void registrationCompleted(long userId, String roleCode, List<Long> administratorIds) {
        List<NotificationEvent> events = new ArrayList<>();
        events.add(new NotificationEvent(
                "account:" + userId + ":registered",
                userId,
                NotificationKind.ACCOUNT,
                "Verify your email address",
                "Your account was created. Verify your email using the link sent to your inbox.",
                "USER",
                userId,
                null,
                null,
                null,
                Map.of()));
        for (Long administratorId : List.copyOf(administratorIds)) {
            events.add(new NotificationEvent(
                    "account:" + userId + ":registration:admin:" + administratorId,
                    administratorId,
                    NotificationKind.ACCOUNT,
                    "New registration awaiting review",
                    "A new " + roleCode.toLowerCase(java.util.Locale.ROOT)
                            + " account is awaiting review.",
                    "USER",
                    userId,
                    "/admin/users",
                    null,
                    null,
                    Map.of()));
        }
        notificationEventPort.createAll(events);
    }

    @Override
    public void emailVerified(long userId) {
        notificationEventPort.create(new NotificationEvent(
                "account:" + userId + ":email-verified",
                userId,
                NotificationKind.ACCOUNT,
                "Email address verified",
                "Your email address has been verified. Your account remains subject to administrator approval.",
                "USER",
                userId,
                null,
                null,
                null,
                Map.of()));
    }

    @Override
    public void accountStatusChanged(
            long userId, String status, String action, LocalDateTime changedAt) {
        String title;
        String message;
        NotificationEmailTemplate emailTemplate = null;
        if ("ACTIVE".equals(status) && "USER_APPROVED".equals(action)) {
            title = "Your account has been approved";
            message = "Your CampusConnect account is active. You can now sign in.";
            emailTemplate = NotificationEmailTemplate.ACCOUNT_APPROVAL;
        } else if ("REJECTED".equals(status)) {
            title = "Your account application was declined";
            message = "Your CampusConnect account application was not approved. Contact your university administrator for details.";
            emailTemplate = NotificationEmailTemplate.ACCOUNT_REJECTION;
        } else if ("SUSPENDED".equals(status)) {
            title = "Account access suspended";
            message = "Your CampusConnect account access has been suspended. Contact your university administrator if you need help.";
        } else {
            title = "Account access restored";
            message = "Your CampusConnect account is active again. You can now sign in.";
        }
        notificationEventPort.create(new NotificationEvent(
                "account:" + userId + ":status:" + status + ":" + changedAt,
                userId,
                NotificationKind.ACCOUNT,
                title,
                message,
                "USER",
                userId,
                "/login",
                emailTemplate,
                emailTemplate == null ? null : "Sign in",
                Map.of()));
    }
}
