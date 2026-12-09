package com.campusconnect.workspace.provider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RawExternalListing(
        String sourceName,
        String externalId,
        String title,
        String companyName,
        String companyLogoUrl,
        String category,
        String description,
        String location,
        boolean remoteFlag,
        List<String> jobTypes,
        BigDecimal stipendAmount,
        String stipendText,
        String currency,
        Integer durationMonths,
        String sourceUrl,
        String applyUrl,
        LocalDateTime publishedAt,
        LocalDateTime applicationDeadline,
        List<String> skills) {

    public RawExternalListing {
        jobTypes = jobTypes == null ? List.of() : List.copyOf(jobTypes);
        skills = skills == null ? List.of() : List.copyOf(skills);
    }
}
