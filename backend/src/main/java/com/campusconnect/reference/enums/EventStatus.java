package com.campusconnect.reference.enums;

public enum EventStatus implements LookupValue {
    UPCOMING(1, "Upcoming", null, 10),
    ONGOING(2, "Ongoing", null, 20),
    COMPLETED(3, "Completed", null, 30),
    CANCELLED(4, "Cancelled", null, 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    EventStatus(int id, String name, String description, int sortOrder) {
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
