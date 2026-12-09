package com.campusconnect.reference.enums;

public enum RoomType implements LookupValue {
    LECTURE_HALL(1, "Lecture hall", null, 10),
    TUTORIAL_ROOM(2, "Tutorial room", null, 20),
    LAB(3, "Laboratory", null, 30),
    SEMINAR_HALL(4, "Seminar hall", null, 40),
    AUDITORIUM(5, "Auditorium", null, 50),
    OTHER(6, "Other", null, 60);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    RoomType(int id, String name, String description, int sortOrder) {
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
