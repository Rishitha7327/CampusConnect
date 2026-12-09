package com.campusconnect.common.audit;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record AuditEvent(
        Long actorUserId,
        String actorEmail,
        String actorRoleCode,
        boolean adminAction,
        String action,
        String entityType,
        String entityId,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        String ipAddress,
        String userAgent) {

    public AuditEvent {
        oldValues = immutableCopy(oldValues);
        newValues = immutableCopy(newValues);
    }

    private static Map<String, Object> immutableCopy(Map<String, Object> values) {
        return values == null ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
