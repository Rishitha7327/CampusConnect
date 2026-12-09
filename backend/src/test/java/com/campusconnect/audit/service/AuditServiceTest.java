package com.campusconnect.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import com.campusconnect.audit.entity.AuditLog;
import com.campusconnect.audit.repository.AuditLogRepository;
import com.campusconnect.common.audit.AuditEvent;
import org.junit.jupiter.api.Test;

class AuditServiceTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-02-03T04:05:06Z");

    private AuditLog appended;
    private final AuditLogRepository repository = auditLog -> {
        appended = auditLog;
        return auditLog;
    };

    @Test
    void appendsTimestampedAuditDataAndRemovesSensitiveNestedValues() {
        AuditService service = new AuditService(
                repository, Clock.fixed(FIXED_TIME, ZoneOffset.UTC));
        AuditEvent event = new AuditEvent(
                17L,
                "actor@example.edu",
                "ADMIN",
                true,
                "USER_UPDATED",
                "USER",
                "42",
                Map.of(
                        "displayName", "A Student",
                        "password", "must-not-be-persisted",
                        "timestamp", FIXED_TIME,
                        "nested", Map.of(
                                "refresh_token", "must-not-be-persisted",
                                "signingKey", "must-not-be-persisted",
                                "enabled", true)),
                Map.of("active", true),
                "192.0.2.10",
                "CampusConnect test agent");

        service.record(event);

        AuditLog saved = appended;
        assertThat(saved).isNotNull();
        assertThat(saved.getActorUserId()).isEqualTo(17L);
        assertThat(saved.getActorEmail()).isEqualTo("actor@example.edu");
        assertThat(saved.getActorRoleCode()).isEqualTo("ADMIN");
        assertThat(saved.isAdminAction()).isTrue();
        assertThat(saved.getAction()).isEqualTo("USER_UPDATED");
        assertThat(saved.getEntityType()).isEqualTo("USER");
        assertThat(saved.getEntityId()).isEqualTo("42");
        assertThat(saved.getCreatedAt()).isEqualTo(FIXED_TIME);
        assertThat(saved.getOldValues().keySet())
                .containsExactlyInAnyOrder("displayName", "timestamp", "nested");
        assertThat(saved.getOldValues()).containsEntry("timestamp", FIXED_TIME.toString());
        Map<?, ?> nestedValues = (Map<?, ?>) saved.getOldValues().get("nested");
        assertThat(nestedValues.containsKey("enabled")).isTrue();
        assertThat(nestedValues).hasSize(1);
        assertThat(saved.getNewValues()).containsEntry("active", true);
    }

    @Test
    void rejectsBlankActionsWithoutAppending() {
        AuditService service = new AuditService(
                repository, Clock.fixed(FIXED_TIME, ZoneOffset.UTC));

        assertThatThrownBy(() -> service.record(new AuditEvent(
                null, null, null, false, " ", null, null, null, null, null, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Audit action must not be blank");
        assertThat(appended).isNull();
    }
}
