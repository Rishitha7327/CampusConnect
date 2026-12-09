package com.campusconnect.announcement.dto;

import java.time.LocalDateTime;
import java.util.Set;

import com.campusconnect.reference.enums.PriorityLevel;
import com.campusconnect.reference.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AnnouncementUpsertRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 60000) String body,
        @NotNull PriorityLevel priority,
        boolean pinned,
        LocalDateTime publishAt,
        LocalDateTime expiresAt,
        @Size(max = 2) Set<@NotNull Role> targetRoles,
        @Size(max = 500) Set<@NotNull @Positive Integer> targetDepartmentIds) {
}
