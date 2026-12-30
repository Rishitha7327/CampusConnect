package com.campusconnect.messaging.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(
        @NotNull @Positive Long recipientId,
        @NotBlank @Size(max = 2000) String body,
        @Size(max = 255) String attachmentName,
        @Size(max = 120) String attachmentMime,
        String attachmentBase64) {
}
