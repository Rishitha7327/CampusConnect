package com.campusconnect.reference.enums;

public enum ProgramLevel implements LookupValue {
    DIPLOMA(1, "Diploma", null, 10),
    UNDERGRADUATE(2, "Undergraduate", null, 20),
    POSTGRADUATE(3, "Postgraduate", null, 30),
    DOCTORAL(4, "Doctoral", null, 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    ProgramLevel(int id, String name, String description, int sortOrder) {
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
