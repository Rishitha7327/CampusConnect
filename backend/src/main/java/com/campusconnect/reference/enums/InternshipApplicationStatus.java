package com.campusconnect.reference.enums;

public enum InternshipApplicationStatus implements LookupValue {
    APPLIED(1, "Applied", null, 10),
    UNDER_REVIEW(2, "Under review", null, 20),
    SHORTLISTED(3, "Shortlisted", null, 30),
    SELECTED(4, "Selected", null, 40),
    REJECTED(5, "Rejected", null, 50),
    WITHDRAWN(6, "Withdrawn", "Withdrawn by the student", 60);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    InternshipApplicationStatus(int id, String name, String description, int sortOrder) {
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
