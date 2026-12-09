package com.campusconnect.announcement.dto;

import java.util.List;

public record AnnouncementPageResponse(
        List<AnnouncementResponse> announcements,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public AnnouncementPageResponse {
        announcements = List.copyOf(announcements);
    }
}
