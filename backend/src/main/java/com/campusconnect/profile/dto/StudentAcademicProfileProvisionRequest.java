package com.campusconnect.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StudentAcademicProfileProvisionRequest(
        @NotBlank @Size(max = 30) String studentNumber,
        @NotNull @Positive Integer departmentId,
        @NotNull @Positive Integer programId,
        @NotNull @Min(1) @Max(20) Integer currentSemesterNumber,
        @NotNull @Min(1901) @Max(2155) Integer admissionYear) {
}
