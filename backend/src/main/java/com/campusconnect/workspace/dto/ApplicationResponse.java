package com.campusconnect.workspace.dto;

import java.time.LocalDateTime;

public record ApplicationResponse(
        Long applicationId,
        Long opportunityId,
        String opportunityTitle,
        String companyName,
        LocalDateTime appliedAt,
        String status,
        String applicationMode,
        String sourceName,
        String applyUrl,
        String remarks) {

    public ApplicationResponse(
            Long applicationId,
            Long opportunityId,
            String opportunityTitle,
            String companyName,
            LocalDateTime appliedAt,
            String status,
            String remarks) {
        this(applicationId, opportunityId, opportunityTitle, companyName,
                appliedAt, status, "INTERNAL", "CAMPUS_ADMIN", null, remarks);
    }
}
