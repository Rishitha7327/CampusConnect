package com.campusconnect.placement.dto;

import java.util.List;

public record PlacementAnalyzeResponse(
        List<String> detectedSkills,
        String aiFeedback,
        String feedbackMode,
        List<OpportunityMatch> recommendations) {
}
