package com.campusconnect.workspace.dto;

import java.util.Map;

public record StudentDashboardResponse(
        int profileCompletionPercentage,
        long activeFacultyCount,
        long upcomingMeetingCount,
        long pendingMeetingCount,
        long availableOpportunityCount,
        long applicationCount,
        Map<String, Long> applicationsByStatus) {
}
