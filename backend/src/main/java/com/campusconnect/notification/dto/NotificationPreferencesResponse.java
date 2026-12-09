package com.campusconnect.notification.dto;

public record NotificationPreferencesResponse(
        boolean inAppEnabled,
        boolean emailEnabled,
        boolean meetingEmailsEnabled,
        boolean announcementEmailsEnabled,
        boolean internshipEmailsEnabled,
        boolean academicEmailsEnabled,
        boolean accountEmailsEnabled) {

    public static NotificationPreferencesResponse defaults() {
        return new NotificationPreferencesResponse(true, true, true, true, true, true, true);
    }
}
