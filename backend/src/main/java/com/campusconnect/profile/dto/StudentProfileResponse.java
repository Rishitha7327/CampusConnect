package com.campusconnect.profile.dto;

import java.util.Objects;

import com.campusconnect.auth.port.profile.StudentAccountProfile;
import com.campusconnect.profile.repository.StudentAcademicDetailsProjection;

public record StudentProfileResponse(
        String fullName,
        String email,
        String phone,
        String accountStatus,
        String profilePicture,
        String dateOfBirth,
        String address,
        int profileCompletionPercentage,
        String studentNumber,
        String departmentName,
        String departmentCode,
        String programName,
        String programCode,
        String programLevel,
        Integer currentSemesterNumber,
        String sectionName,
        String admissionYear,
        String semesterName,
        String termTypeName,
        String academicYearLabel) {

    public static StudentProfileResponse from(
            StudentAccountProfile user,
            StudentAcademicDetailsProjection academicDetails,
            boolean hasUploadedPicture) {
        String studentNumber = academicDetails == null ? null : academicDetails.getStudentNumber();
        String departmentName = academicDetails == null ? null : academicDetails.getDepartmentName();
        String programName = academicDetails == null ? null : academicDetails.getProgramName();
        Integer semesterNumber = academicDetails == null
                ? null : academicDetails.getCurrentSemesterNumber();
        String admissionYear = academicDetails == null ? null : academicDetails.getAdmissionYear();
        String profilePicture = hasUploadedPicture
                ? "/api/v1/student/profile/picture" : user.profilePicture();
        int completedFields = (int) java.util.stream.Stream.of(
                        user.fullName(),
                        user.email(),
                        user.phone(),
                        user.dateOfBirth(),
                        user.address(),
                        profilePicture,
                        studentNumber,
                        departmentName,
                        programName,
                        semesterNumber,
                        admissionYear)
                .filter(Objects::nonNull)
                .filter(value -> !(value instanceof String text) || !text.isBlank())
                .count();
        return new StudentProfileResponse(
                user.fullName(),
                user.email(),
                user.phone(),
                user.accountStatus().getName(),
                profilePicture,
                user.dateOfBirth() == null ? null : user.dateOfBirth().toString(),
                user.address(),
                Math.round(completedFields * 100.0f / 11),
                studentNumber,
                departmentName,
                academicDetails == null ? null : academicDetails.getDepartmentCode(),
                programName,
                academicDetails == null ? null : academicDetails.getProgramCode(),
                academicDetails == null ? null : academicDetails.getProgramLevel(),
                semesterNumber,
                academicDetails == null ? null : academicDetails.getSectionName(),
                admissionYear,
                academicDetails == null ? null : academicDetails.getSemesterName(),
                academicDetails == null ? null : academicDetails.getTermTypeName(),
                academicDetails == null ? null : academicDetails.getAcademicYearLabel());
    }
}
