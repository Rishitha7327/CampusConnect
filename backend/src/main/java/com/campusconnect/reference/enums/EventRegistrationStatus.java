package com.campusconnect.reference.enums;

public enum EventRegistrationStatus implements LookupValue {
    REGISTERED(1, "Registered", null, 10),
    WAITLISTED(2, "Waitlisted", null, 20),
    CANCELLED(3, "Cancelled", null, 30),
    ATTENDED(4, "Attended", null, 40),
    NO_SHOW(5, "No show", null, 50);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    EventRegistrationStatus(int id, String name, String description, int sortOrder) {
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
