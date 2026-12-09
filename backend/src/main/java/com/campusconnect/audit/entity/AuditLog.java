package com.campusconnect.audit.entity;

import java.time.Instant;
import java.util.Map;

import com.campusconnect.audit.json.AuditValueSanitizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "audit_logs")
@Immutable
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id", nullable = false)
    private Long auditId;

    @Column(name = "actor_user_id")
    private Long actorUserId;

    @Column(name = "actor_email", length = 255)
    private String actorEmail;

    @Column(name = "actor_role_code", length = 40)
    private String actorRoleCode;

    @Column(name = "is_admin_action", nullable = false)
    private boolean adminAction;

    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Column(name = "entity_type", length = 100)
    private String entityType;

    @Column(name = "entity_id", length = 64)
    private String entityId;

    @Column(name = "description", length = 500)
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_values", columnDefinition = "json")
    private Map<String, Object> oldValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", columnDefinition = "json")
    private Map<String, Object> newValues;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditLog() {
    }

    public AuditLog(
            Long actorUserId,
            String actorEmail,
            String actorRoleCode,
            boolean adminAction,
            String action,
            String entityType,
            String entityId,
            Map<String, ?> oldValues,
            Map<String, ?> newValues,
            String ipAddress,
            String userAgent,
            Instant createdAt) {
        this.actorUserId = actorUserId;
        this.actorEmail = actorEmail;
        this.actorRoleCode = actorRoleCode;
        this.adminAction = adminAction;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.description = null;
        this.oldValues = AuditValueSanitizer.sanitize(oldValues);
        this.newValues = AuditValueSanitizer.sanitize(newValues);
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.createdAt = createdAt;
    }

    public Long getAuditId() { return auditId; }
    public Long getActorUserId() { return actorUserId; }
    public String getActorEmail() { return actorEmail; }
    public String getActorRoleCode() { return actorRoleCode; }
    public boolean isAdminAction() { return adminAction; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getDescription() { return description; }
    public Map<String, Object> getOldValues() { return oldValues; }
    public Map<String, Object> getNewValues() { return newValues; }
    public String getIpAddress() { return ipAddress; }
    public String getUserAgent() { return userAgent; }
    public Instant getCreatedAt() { return createdAt; }
}
