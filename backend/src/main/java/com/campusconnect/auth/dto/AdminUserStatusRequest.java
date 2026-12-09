package com.campusconnect.auth.dto;

import jakarta.validation.constraints.Size;

public record AdminUserStatusRequest(
        @Size(max = 500, message = "Reason must be 500 characters or fewer.")
        String reason) {
}
