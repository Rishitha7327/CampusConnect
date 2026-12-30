package com.campusconnect.workspace.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MeetingRescheduleRequest(
        @NotNull @Positive Long newSlotId,
        @Size(max = 500) String reason) {
}
