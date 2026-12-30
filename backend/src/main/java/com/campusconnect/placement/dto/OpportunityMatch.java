package com.campusconnect.placement.dto;

import java.util.List;

public record OpportunityMatch(
        Long opportunityId,
        String title,
        String companyName,
        String location,
        String workMode,
        int matchScore,
        String eligibilityStatus,
        List<String> matchedSkills,
        List<String> missingSkills) {
}
