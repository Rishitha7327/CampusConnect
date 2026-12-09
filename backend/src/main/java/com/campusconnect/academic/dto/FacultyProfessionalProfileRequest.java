package com.campusconnect.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record FacultyProfessionalProfileRequest(
        @NotNull @Positive Integer departmentId,
        @NotBlank @Size(max = 100) String designation,
        @Size(max = 255) String qualification,
        @Size(max = 500) String researchInterests,
        @Size(max = 16000) String biography,
        @Size(max = 16000) String professionalExperience,
        @NotNull Boolean listedInDirectory) {
}
