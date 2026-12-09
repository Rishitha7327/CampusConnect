package com.campusconnect.reference.enums;

public enum CorrectionRequestStatus implements LookupValue {
    PENDING(1, "Pending", null, 10),
    APPROVED(2, "Approved", null, 20),
    REJECTED(3, "Rejected", null, 30),
    CANCELLED(4, "Cancelled", "Withdrawn by the student", 40);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    CorrectionRequestStatus(int id, String name, String description, int sortOrder) {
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
