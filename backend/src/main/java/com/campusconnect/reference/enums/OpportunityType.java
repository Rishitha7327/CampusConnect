package com.campusconnect.reference.enums;

public enum OpportunityType implements LookupValue {
    INTERNSHIP(1, "Internship", null, 10),
    JOB(2, "Job", null, 20),
    RESEARCH(3, "Research position", null, 30),
    FELLOWSHIP(4, "Fellowship", null, 40),
    TRAINING(5, "Training", null, 50);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    OpportunityType(int id, String name, String description, int sortOrder) {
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
