package com.campusconnect.profile.dto;

import com.campusconnect.profile.repository.StudentProgramOptionProjection;

public record StudentAcademicProgramOptionResponse(
        Integer programId,
        String name,
        String code) {

    public static StudentAcademicProgramOptionResponse from(
            StudentProgramOptionProjection projection) {
        return new StudentAcademicProgramOptionResponse(
                projection.getProgramId(),
                projection.getName(),
                projection.getCode());
    }
}
