package com.campusconnect.reference.enums;

public enum ExamType implements LookupValue {
    QUIZ(1, "Quiz", null, 10),
    INTERNAL(2, "Internal assessment", null, 20),
    MIDTERM(3, "Mid-term", null, 30),
    PRACTICAL(4, "Practical", null, 40),
    FINAL(5, "Final / end-semester", null, 50),
    SUPPLEMENTARY(6, "Supplementary", null, 60);

    private final int id;
    private final String name;
    private final String description;
    private final int sortOrder;

    ExamType(int id, String name, String description, int sortOrder) {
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
