package com.campusconnect.audit.mapper;

import com.campusconnect.audit.dto.AuditLogDto;
import com.campusconnect.audit.entity.AuditLog;

public final class AuditLogMapper {

    private AuditLogMapper() {
    }

    public static AuditLogDto toDto(AuditLog auditLog) {
        return new AuditLogDto(
                auditLog.getAuditId(),
                auditLog.getActorUserId(),
                auditLog.getActorEmail(),
                auditLog.getActorRoleCode(),
                auditLog.isAdminAction(),
                auditLog.getAction(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getDescription(),
                auditLog.getOldValues(),
                auditLog.getNewValues(),
                auditLog.getIpAddress(),
                auditLog.getUserAgent(),
                auditLog.getCreatedAt());
    }
}
