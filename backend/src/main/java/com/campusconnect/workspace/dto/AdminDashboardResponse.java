package com.campusconnect.workspace.dto;

public record AdminDashboardResponse(
        long totalUsers,
        long pendingApprovals,
        long activeStudents,
        long activeFaculty,
        long activeDepartments,
        long activeOpportunities,
        long publishedAnnouncements) {
}
