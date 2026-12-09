package com.campusconnect.reference.enums;

public enum NotificationType implements LookupValue {
    ANNOUNCEMENT(1, "Announcement", null, 10),
    ASSIGNMENT(2, "Assignment", null, 20),
    SUBMISSION(3, "Submission", null, 30),
    EXAM(4, "Examination", null, 40),
    ATTENDANCE(5, "Attendance", null, 50),
    MEETING(6, "Meeting", null, 60),
    MESSAGE(7, "Message", null, 70),
    EVENT(8, "Event", null, 80),
    INTERNSHIP(9, "Internship / opportunity", null, 90),
    ACCOUNT(10, "Account", null, 100),
    SYSTEM(11, "System", null, 110);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    NotificationType(int id, String name, String description, int sortOrder) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
    }

    @Override public int getId() { return id; }
    @Override public String getName() { return name; }
    @Override public String getDescription() { return description; }
    @Override public int getSortOrder() { return sortOrder; }
}
