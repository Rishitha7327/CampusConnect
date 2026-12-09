package com.campusconnect.academic.dto;

import com.campusconnect.academic.repository.FacultyDirectoryProjection;

public record FacultyProfileResponse(
        Long facultyId,
        String name,
        String email,
        String profilePicture,
        String designation,
        Integer departmentId,
        String departmentName,
        String qualification,
        String researchInterests,
        String biography,
        String professionalExperience,
        boolean cabinAssigned,
        String cabinBuilding,
        String cabinFloor,
        String cabinRoom,
        String cabinDescription) {

    public static FacultyProfileResponse from(FacultyDirectoryProjection faculty) {
        return new FacultyProfileResponse(
                faculty.getFacultyId(),
                faculty.getName(),
                faculty.getEmail(),
                faculty.getProfilePicture(),
                faculty.getDesignation(),
                faculty.getDepartmentId(),
                faculty.getDepartmentName(),
                faculty.getQualification(),
                faculty.getResearchInterests(),
                faculty.getBiography(),
                faculty.getProfessionalExperience(),
                faculty.getCabinAssigned() != null && faculty.getCabinAssigned().intValue() != 0,
                faculty.getCabinBuilding(),
                faculty.getCabinFloor(),
                faculty.getCabinRoom(),
                faculty.getCabinDescription());
    }
}
