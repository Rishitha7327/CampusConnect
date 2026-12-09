package com.campusconnect.academic.dto;

import java.util.List;

public record FacultyProfileCandidatePageResponse(
        List<FacultyProfileCandidateResponse> candidates,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public FacultyProfileCandidatePageResponse {
        candidates = List.copyOf(candidates);
    }
}
