package com.campusconnect.workspace.dto;

import jakarta.validation.constraints.Size;

public record MeetingDecisionRequest(@Size(max = 500) String responseNote) {
}
