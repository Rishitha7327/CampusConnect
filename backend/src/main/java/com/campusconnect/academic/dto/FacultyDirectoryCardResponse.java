package com.campusconnect.academic.dto;

import com.campusconnect.academic.repository.FacultyDirectoryProjection;

public record FacultyDirectoryCardResponse(
        Long facultyId,
        String name,
        String email,
        String facultyNumber,
        String profilePicture,
        String designation,
        Integer departmentId,
        String departmentName,
        String qualification,
        boolean cabinAssigned,
        String cabinBuilding,
        String cabinFloor,
        String cabinRoom,
        String cabinDescription) {

    public static FacultyDirectoryCardResponse from(FacultyDirectoryProjection faculty) {
        return new FacultyDirectoryCardResponse(
                faculty.getFacultyId(),
                faculty.getName(),
                faculty.getEmail(),
                faculty.getFacultyNumber(),
                faculty.getProfilePicture(),
                faculty.getDesignation(),
                faculty.getDepartmentId(),
                faculty.getDepartmentName(),
                faculty.getQualification(),
                faculty.getCabinAssigned() != null && faculty.getCabinAssigned().intValue() != 0,
                faculty.getCabinBuilding(),
                faculty.getCabinFloor(),
                faculty.getCabinRoom(),
                faculty.getCabinDescription());
    }
}
