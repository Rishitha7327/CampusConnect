package com.campusconnect.academic.dto;

import jakarta.validation.constraints.NotNull;

public record DepartmentStatusRequest(@NotNull Boolean active) {
}
