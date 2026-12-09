package com.campusconnect.profile.dto;

import java.util.List;

public record AdminStudentPageResponse(
        List<AdminStudentSummaryResponse> students,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public AdminStudentPageResponse {
        students = List.copyOf(students);
    }
}
