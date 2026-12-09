package com.campusconnect.reference.enums;

public enum EventCategory implements LookupValue {
    ACADEMIC(1, "Academic", null, 10),
    WORKSHOP(2, "Workshop", null, 20),
    SEMINAR(3, "Seminar", null, 30),
    TECHNICAL(4, "Technical", null, 40),
    CULTURAL(5, "Cultural", null, 50),
    SPORTS(6, "Sports", null, 60),
    SOCIAL(7, "Social", null, 70),
    OTHER(8, "Other", null, 80);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    EventCategory(int id, String name, String description, int sortOrder) {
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
