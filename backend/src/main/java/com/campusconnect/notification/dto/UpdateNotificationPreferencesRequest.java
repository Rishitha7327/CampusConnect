package com.campusconnect.notification.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateNotificationPreferencesRequest(
        @NotNull Boolean inAppEnabled,
        @NotNull Boolean emailEnabled,
        @NotNull Boolean meetingEmailsEnabled,
        @NotNull Boolean announcementEmailsEnabled,
        @NotNull Boolean internshipEmailsEnabled,
        @NotNull Boolean academicEmailsEnabled,
        @NotNull Boolean accountEmailsEnabled) {

    public NotificationPreferencesResponse toResponse() {
        return new NotificationPreferencesResponse(
                inAppEnabled,
                emailEnabled,
                meetingEmailsEnabled,
                announcementEmailsEnabled,
                internshipEmailsEnabled,
                academicEmailsEnabled,
                accountEmailsEnabled);
    }
}
