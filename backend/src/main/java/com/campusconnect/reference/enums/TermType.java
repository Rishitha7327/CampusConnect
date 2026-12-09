package com.campusconnect.reference.enums;

public enum TermType implements LookupValue {
    ODD(1, "Odd semester", null, 10),
    EVEN(2, "Even semester", null, 20),
    SUMMER(3, "Summer term", null, 30);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    TermType(int id, String name, String description, int sortOrder) {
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
