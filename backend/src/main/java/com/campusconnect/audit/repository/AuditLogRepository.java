package com.campusconnect.audit.repository;

import com.campusconnect.audit.entity.AuditLog;

public interface AuditLogRepository {

    AuditLog append(AuditLog auditLog);
}
