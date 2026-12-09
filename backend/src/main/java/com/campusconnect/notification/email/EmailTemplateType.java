package com.campusconnect.notification.email;

public enum EmailTemplateType {
    VERIFICATION("verification", "Verify your CampusConnect email"),
    PASSWORD_RESET("password-reset", "Reset your CampusConnect password"),
    ACCOUNT_APPROVAL("account-approval", "Your CampusConnect account is approved"),
    ACCOUNT_REJECTION("account-rejection", "Update on your CampusConnect account"),
    MEETING_REQUEST("meeting-request", "New CampusConnect meeting request"),
    MEETING_STATUS_UPDATE("meeting-status-update", "CampusConnect meeting update"),
    INTERNSHIP_APPLICATION("internship-application", "CampusConnect internship application update"),
    ANNOUNCEMENT("announcement", "CampusConnect announcement"),
    MEETING_REMINDER("meeting-reminder", "Upcoming CampusConnect meeting");

    private final String templateName;
    private final String subject;

    EmailTemplateType(String templateName, String subject) {
        this.templateName = templateName;
        this.subject = subject;
    }

    public String templateName() {
        return templateName;
    }

    public String subject() {
        return subject;
    }
}
