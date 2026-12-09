package com.campusconnect.academic.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FacultyProfileUpsertRequest(
        @NotBlank @Size(max = 30) String facultyNumber,
        @NotNull @Positive Integer departmentId,
        @NotBlank @Size(max = 100) String designation,
        @Size(max = 255) String qualification,
        @Size(max = 500) String researchInterests,
        @Size(max = 16000) String biography,
        @Size(max = 16000) String professionalExperience,
        LocalDate joinedOn,
        @NotNull Boolean listedInDirectory,
        @Size(max = 20) String phone,
        @Size(max = 100) String cabinBuilding,
        @Size(max = 10) String cabinFloor,
        @Size(max = 30) String cabinRoom,
        @Size(max = 255) String cabinDescription) {
}
