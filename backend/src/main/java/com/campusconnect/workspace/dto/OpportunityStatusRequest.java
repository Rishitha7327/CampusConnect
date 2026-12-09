package com.campusconnect.workspace.dto;

import jakarta.validation.constraints.NotNull;

public record OpportunityStatusRequest(@NotNull Boolean active) {
}
