package com.campusconnect.reference.enums;

public enum AccountStatus implements LookupValue {
    PENDING(1, "Pending", "Registered, awaiting admin approval", 10),
    ACTIVE(2, "Active", "Approved and allowed to sign in", 20),
    REJECTED(3, "Rejected", "Registration rejected by an admin", 30),
    SUSPENDED(4, "Suspended", "Temporarily blocked by an admin", 40),
    DEACTIVATED(5, "Deactivated", "Permanently closed (graduated, left institution)", 50);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    AccountStatus(int id, String name, String description, int sortOrder) {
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
