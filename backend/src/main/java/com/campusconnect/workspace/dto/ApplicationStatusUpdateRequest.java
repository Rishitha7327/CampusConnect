package com.campusconnect.workspace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApplicationStatusUpdateRequest(
        @NotBlank
        @Pattern(regexp = "SUBMITTED|UNDER_REVIEW|SHORTLISTED|REJECTED|SELECTED")
        String status,
        @Size(max = 500) String remarks) {
}
