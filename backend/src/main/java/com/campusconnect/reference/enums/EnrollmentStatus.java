package com.campusconnect.reference.enums;

public enum EnrollmentStatus implements LookupValue {
    ENROLLED(1, "Enrolled", null, 10),
    DROPPED(2, "Dropped", "Dropped within the add/drop window", 20),
    WITHDRAWN(3, "Withdrawn", "Withdrawn after the add/drop window", 30),
    COMPLETED(4, "Completed", null, 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    EnrollmentStatus(int id, String name, String description, int sortOrder) {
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
