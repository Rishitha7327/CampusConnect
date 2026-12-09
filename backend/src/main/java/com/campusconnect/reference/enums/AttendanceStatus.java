package com.campusconnect.reference.enums;

public enum AttendanceStatus implements LookupValue {
    PRESENT(1, "Present", null, 10),
    ABSENT(2, "Absent", null, 20),
    LATE(3, "Late", null, 30),
    EXCUSED(4, "Excused", "Absent with approved excuse", 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    AttendanceStatus(int id, String name, String description, int sortOrder) {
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
