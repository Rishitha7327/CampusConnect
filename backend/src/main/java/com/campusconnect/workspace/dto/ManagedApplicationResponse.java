package com.campusconnect.workspace.dto;

import java.time.LocalDateTime;

public record ManagedApplicationResponse(
        Long applicationId,
        Long opportunityId,
        String opportunityTitle,
        String studentName,
        LocalDateTime appliedAt,
        String status,
        String applicationMode,
        String coverLetter,
        String remarks) {

    public ManagedApplicationResponse(
            Long applicationId,
            Long opportunityId,
            String opportunityTitle,
            String studentName,
            LocalDateTime appliedAt,
            String status,
            String coverLetter,
            String remarks) {
        this(applicationId, opportunityId, opportunityTitle, studentName,
                appliedAt, status, "INTERNAL", coverLetter, remarks);
    }
}
