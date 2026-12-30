package com.campusconnect.messaging.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SendGroupMessageRequest(
        @NotNull @Positive Integer departmentId,
        @NotBlank @Size(max = 2000) String body,
        Boolean announcement) {
}
