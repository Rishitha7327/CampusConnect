package com.campusconnect.academic.dto;

import jakarta.validation.constraints.NotNull;

public record FacultyProfileStatusRequest(@NotNull Boolean active) {
}
