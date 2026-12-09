package com.campusconnect.academic.dto;

import com.campusconnect.academic.repository.FacultyProfileCandidateProjection;

public record FacultyProfileCandidateResponse(
        Long userId, String name, String email, String phone) {

    public static FacultyProfileCandidateResponse from(
            FacultyProfileCandidateProjection candidate) {
        return new FacultyProfileCandidateResponse(
                candidate.getUserId(),
                candidate.getName(),
                candidate.getEmail(),
                candidate.getPhone());
    }
}
