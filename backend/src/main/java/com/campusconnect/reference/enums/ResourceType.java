package com.campusconnect.reference.enums;

public enum ResourceType implements LookupValue {
    DOCUMENT(1, "Document", null, 10),
    PRESENTATION(2, "Presentation", null, 20),
    NOTES(3, "Notes", null, 30),
    QUESTION_PAPER(4, "Question paper", null, 40),
    VIDEO(5, "Video", null, 50),
    LINK(6, "External link", null, 60),
    OTHER(7, "Other", null, 70);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    ResourceType(int id, String name, String description, int sortOrder) {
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
