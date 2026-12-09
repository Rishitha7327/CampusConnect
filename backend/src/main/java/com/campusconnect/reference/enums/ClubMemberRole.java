package com.campusconnect.reference.enums;

public enum ClubMemberRole implements LookupValue {
    MEMBER(1, "Member", null, 10),
    COORDINATOR(2, "Coordinator", null, 20),
    SECRETARY(3, "Secretary", null, 30),
    VICE_PRESIDENT(4, "Vice president", null, 40),
    PRESIDENT(5, "President", null, 50);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    ClubMemberRole(int id, String name, String description, int sortOrder) {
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
