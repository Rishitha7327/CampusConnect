package com.campusconnect.academic.dto;

import java.util.List;

public record FacultyProfileAdminPageResponse(
        List<FacultyProfileRecordResponse> profiles,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public FacultyProfileAdminPageResponse {
        profiles = List.copyOf(profiles);
    }
}
