package com.campusconnect.reference.enums;

public enum SubjectType implements LookupValue {
    THEORY(1, "Theory", null, 10),
    LAB(2, "Laboratory", null, 20),
    THEORY_LAB(3, "Theory + Lab", null, 30),
    ELECTIVE(4, "Elective", null, 40),
    PROJECT(5, "Project", null, 50),
    SEMINAR(6, "Seminar", null, 60);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    SubjectType(int id, String name, String description, int sortOrder) {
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
