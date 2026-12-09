package com.campusconnect.audit.repository;

import com.campusconnect.audit.entity.AuditLog;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

@Repository
public class JpaAuditLogRepository implements AuditLogRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public AuditLog append(AuditLog auditLog) {
        entityManager.persist(auditLog);
        return auditLog;
    }
}
