package com.campusconnect.audit.dto;

import java.time.Instant;
import java.util.Map;

import com.campusconnect.audit.json.AuditValueSanitizer;

public record AuditLogDto(
        Long auditId,
        Long actorUserId,
        String actorEmail,
        String actorRoleCode,
        boolean adminAction,
        String action,
        String entityType,
        String entityId,
        String description,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        String ipAddress,
        String userAgent,
        Instant createdAt) {

    public AuditLogDto {
        oldValues = AuditValueSanitizer.sanitize(oldValues);
        newValues = AuditValueSanitizer.sanitize(newValues);
    }
}
