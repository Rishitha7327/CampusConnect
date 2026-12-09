package com.campusconnect.reference.enums;

public enum Role implements LookupValue {
    ADMIN(1, "Administrator", "Full administrative access", 10),
    FACULTY(2, "Faculty", "Teaching staff", 20),
    STUDENT(3, "Student", "Enrolled student", 30);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    Role(int id, String name, String description, int sortOrder) {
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
