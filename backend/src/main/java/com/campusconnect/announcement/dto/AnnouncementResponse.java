package com.campusconnect.announcement.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import com.campusconnect.announcement.entity.Announcement;

public record AnnouncementResponse(
        Long announcementId,
        Long authorUserId,
        String title,
        String body,
        String priority,
        String status,
        boolean pinned,
        LocalDateTime publishAt,
        LocalDateTime publishedAt,
        LocalDateTime expiresAt,
        Instant createdAt,
        Instant updatedAt,
        List<String> targetRoles,
        List<Integer> targetDepartmentIds) {

    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(
                announcement.getAnnouncementId(),
                announcement.getAuthorUserId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getPriority().name(),
                announcement.getStatus().name(),
                announcement.isPinned(),
                announcement.getPublishAt(),
                announcement.getPublishedAt(),
                announcement.getExpiresAt(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt(),
                announcement.getTargetRoles().stream()
                        .map(Enum::name)
                        .sorted()
                        .toList(),
                announcement.getTargetDepartmentIds().stream()
                        .sorted()
                        .toList());
    }
}
