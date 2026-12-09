package com.campusconnect.reference.enums;

public enum AnnouncementStatus implements LookupValue {
    DRAFT(1, "Draft", null, 10),
    PUBLISHED(2, "Published", null, 20),
    ARCHIVED(3, "Archived", null, 30);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    AnnouncementStatus(int id, String name, String description, int sortOrder) {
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
