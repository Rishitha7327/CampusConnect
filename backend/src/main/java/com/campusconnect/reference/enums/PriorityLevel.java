package com.campusconnect.reference.enums;

public enum PriorityLevel implements LookupValue {
    LOW(1, "Low", null, 10),
    NORMAL(2, "Normal", null, 20),
    HIGH(3, "High", null, 30),
    URGENT(4, "Urgent", null, 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    PriorityLevel(int id, String name, String description, int sortOrder) {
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
