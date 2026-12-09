package com.campusconnect.workspace.provider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record NormalizedInternship(
        String sourceName,
        String externalId,
        String title,
        String companyName,
        String companyLogoUrl,
        String category,
        String description,
        String location,
        String workMode,
        boolean remote,
        BigDecimal stipendAmount,
        String stipendText,
        String currency,
        Boolean paid,
        Integer durationMonths,
        String sourceUrl,
        String applyUrl,
        LocalDateTime publishedAt,
        LocalDateTime applicationDeadline,
        List<String> skills) {

    public NormalizedInternship {
        skills = skills == null ? List.of() : List.copyOf(skills);
    }
}
