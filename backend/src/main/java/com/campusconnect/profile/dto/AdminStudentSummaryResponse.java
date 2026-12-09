package com.campusconnect.profile.dto;

import java.time.Instant;
import java.time.LocalDateTime;

import com.campusconnect.profile.repository.AdminStudentSummaryProjection;

public record AdminStudentSummaryResponse(
        Long userId,
        String fullName,
        String email,
        String phone,
        String accountStatus,
        LocalDateTime emailVerifiedAt,
        Instant registeredAt,
        String studentNumber,
        Integer departmentId,
        String departmentName,
        String departmentCode,
        String programName,
        Integer currentSemesterNumber,
        String sectionName,
        String admissionYear) {

    public static AdminStudentSummaryResponse from(AdminStudentSummaryProjection student) {
        return new AdminStudentSummaryResponse(
                student.getUserId(),
                student.getFullName(),
                student.getEmail(),
                student.getPhone(),
                student.getAccountStatus(),
                student.getEmailVerifiedAt(),
                student.getRegisteredAt(),
                student.getStudentNumber(),
                student.getDepartmentId(),
                student.getDepartmentName(),
                student.getDepartmentCode(),
                student.getProgramName(),
                student.getCurrentSemesterNumber(),
                student.getSectionName(),
                student.getAdmissionYear());
    }
}
