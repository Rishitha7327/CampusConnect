package com.campusconnect.workspace.dto;

import jakarta.validation.constraints.Size;

public record ApplyOpportunityRequest(
        @Size(max = 10000) String coverLetter,
        Boolean externalConfirmed) {

    public ApplyOpportunityRequest(String coverLetter) {
        this(coverLetter, Boolean.FALSE);
    }
}
