package com.campusconnect.academic.dto;

import java.util.List;

public record FacultyDirectoryPageResponse(
        List<FacultyDirectoryCardResponse> faculty,
        List<FacultyDepartmentResponse> departments,
        List<String> designations,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public FacultyDirectoryPageResponse {
        faculty = List.copyOf(faculty);
        departments = List.copyOf(departments);
        designations = List.copyOf(designations);
    }
}
