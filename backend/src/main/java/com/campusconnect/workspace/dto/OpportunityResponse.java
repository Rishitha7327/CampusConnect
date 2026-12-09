package com.campusconnect.workspace.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OpportunityResponse(
        Long opportunityId,
        String type,
        String category,
        String title,
        String companyName,
        String companyLogoUrl,
        Integer departmentId,
        String departmentName,
        String description,
        String eligibilityCriteria,
        String location,
        String workMode,
        boolean remote,
        BigDecimal stipendAmount,
        String stipendText,
        String currency,
        Boolean paid,
        Integer durationMonths,
        String sourceName,
        String sourceUrl,
        String applyUrl,
        LocalDateTime publishedAt,
        LocalDateTime lastVerifiedAt,
        LocalDateTime applicationDeadline,
        boolean verified,
        boolean active,
        boolean expired,
        boolean externalApplication,
        List<String> skills) {

    public OpportunityResponse {
        skills = skills == null ? List.of() : List.copyOf(skills);
    }

    public OpportunityResponse(
            Long opportunityId,
            String type,
            String title,
            String companyName,
            Integer departmentId,
            String departmentName,
            String description,
            String eligibilityCriteria,
            String location,
            boolean remote,
            BigDecimal stipendAmount,
            String currency,
            Integer durationMonths,
            String applyUrl,
            LocalDateTime applicationDeadline,
            List<String> skills) {
        this(
                opportunityId,
                type,
                "GENERAL",
                title,
                companyName,
                null,
                departmentId,
                departmentName,
                description,
                eligibilityCriteria,
                location,
                remote ? "REMOTE" : "ONSITE",
                remote,
                stipendAmount,
                null,
                currency,
                stipendAmount == null ? null : stipendAmount.compareTo(BigDecimal.ZERO) > 0,
                durationMonths,
                "CAMPUS_ADMIN",
                null,
                applyUrl,
                null,
                null,
                applicationDeadline,
                true,
                true,
                applicationDeadline != null && applicationDeadline.isBefore(LocalDateTime.now()),
                applyUrl != null && !applyUrl.isBlank(),
                skills);
    }
}
