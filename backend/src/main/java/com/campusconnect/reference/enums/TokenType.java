package com.campusconnect.reference.enums;

public enum TokenType implements LookupValue {
    EMAIL_VERIFICATION(1, "Email verification", null, 10),
    PASSWORD_RESET(2, "Password reset", null, 20);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    TokenType(int id, String name, String description, int sortOrder) {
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
