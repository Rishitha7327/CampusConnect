package com.campusconnect.audit.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.campusconnect.audit.entity.AuditLog;
import com.campusconnect.audit.repository.AuditLogRepository;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.port.AuditPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService implements AuditPort {

    private final AuditLogRepository repository;
    private final Clock clock;

    @Autowired
    public AuditService(AuditLogRepository repository) {
        this(repository, Clock.systemUTC());
    }

    AuditService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void record(AuditEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        if (event.action() == null || event.action().isBlank()) {
            throw new IllegalArgumentException("Audit action must not be blank");
        }
        repository.append(new AuditLog(
                event.actorUserId(),
                event.actorEmail(),
                event.actorRoleCode(),
                event.adminAction(),
                event.action(),
                event.entityType(),
                event.entityId(),
                event.oldValues(),
                event.newValues(),
                event.ipAddress(),
                event.userAgent(),
                Instant.now(clock)));
    }
}
