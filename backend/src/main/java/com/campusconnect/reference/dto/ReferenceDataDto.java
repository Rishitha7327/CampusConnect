package com.campusconnect.reference.dto;

public record ReferenceDataDto(
        int id,
        String code,
        String name,
        String description,
        int sortOrder,
        boolean active) {
}
