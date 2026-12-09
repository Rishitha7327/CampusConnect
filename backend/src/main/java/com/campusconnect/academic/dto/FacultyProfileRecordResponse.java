package com.campusconnect.academic.dto;

import java.time.LocalDate;

import com.campusconnect.academic.repository.FacultyProfileDetailsProjection;

public record FacultyProfileRecordResponse(
        Long userId,
        String name,
        String email,
        String facultyNumber,
        Integer departmentId,
        String departmentCode,
        String departmentName,
        String designation,
        String qualification,
        String researchInterests,
        String biography,
        String professionalExperience,
        String profilePicture,
        LocalDate joinedOn,
        boolean listedInDirectory,
        String phone,
        String cabinBuilding,
        String cabinFloor,
        String cabinRoom,
        String cabinDescription,
        boolean active) {

    public static FacultyProfileRecordResponse from(FacultyProfileDetailsProjection profile) {
        Number listed = profile.getListedInDirectory();
        return new FacultyProfileRecordResponse(
                profile.getUserId(),
                profile.getName(),
                profile.getEmail(),
                profile.getFacultyNumber(),
                profile.getDepartmentId(),
                profile.getDepartmentCode(),
                profile.getDepartmentName(),
                profile.getDesignation(),
                profile.getQualification(),
                profile.getResearchInterests(),
                profile.getBiography(),
                profile.getProfessionalExperience(),
                profile.getProfilePicture(),
                profile.getJoinedOn(),
                listed != null && listed.intValue() != 0,
                profile.getPhone(),
                profile.getCabinBuilding(),
                profile.getCabinFloor(),
                profile.getCabinRoom(),
                profile.getCabinDescription(),
                profile.getActive() != null && profile.getActive().intValue() != 0);
    }
}
