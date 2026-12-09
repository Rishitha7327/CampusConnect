package com.campusconnect.reference.enums;

public enum AssignmentStatus implements LookupValue {
    DRAFT(1, "Draft", "Not visible to students", 10),
    PUBLISHED(2, "Published", "Visible and open for submission", 20),
    CLOSED(3, "Closed", "No further submissions", 30);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    AssignmentStatus(int id, String name, String description, int sortOrder) {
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
