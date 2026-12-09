package com.campusconnect.reference.enums;

public enum SubmissionStatus implements LookupValue {
    SUBMITTED(1, "Submitted", null, 10),
    LATE(2, "Late", "Submitted after the due date", 20),
    EVALUATED(3, "Evaluated", "Marks and feedback recorded", 30);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    SubmissionStatus(int id, String name, String description, int sortOrder) {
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
