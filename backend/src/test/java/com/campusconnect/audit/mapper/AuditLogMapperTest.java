package com.campusconnect.audit.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;

import com.campusconnect.audit.dto.AuditLogDto;
import com.campusconnect.audit.entity.AuditLog;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AuditLogMapperTest {

    @Test
    void mapsTheSchemaFieldsAndKeepsSensitiveKeysOutOfTheDto() {
        Instant createdAt = Instant.parse("2026-01-02T03:04:05Z");
        AuditLog auditLog = new AuditLog(
                17L,
                "actor@example.edu",
                "ADMIN",
                true,
                "USER_UPDATED",
                "USER",
                "42",
                Map.of("displayName", "A Student", "password", "do-not-store"),
                Map.of("active", true),
                "2001:db8::1",
                "CampusConnect test agent",
                createdAt);
        ReflectionTestUtils.setField(auditLog, "auditId", 99L);

        AuditLogDto dto = AuditLogMapper.toDto(auditLog);

        assertThat(dto.auditId()).isEqualTo(99L);
        assertThat(dto.actorUserId()).isEqualTo(17L);
        assertThat(dto.actorEmail()).isEqualTo("actor@example.edu");
        assertThat(dto.actorRoleCode()).isEqualTo("ADMIN");
        assertThat(dto.adminAction()).isTrue();
        assertThat(dto.action()).isEqualTo("USER_UPDATED");
        assertThat(dto.entityType()).isEqualTo("USER");
        assertThat(dto.entityId()).isEqualTo("42");
        assertThat(dto.createdAt()).isEqualTo(createdAt);
        assertThat(dto.oldValues()).containsOnlyKeys("displayName");
        assertThat(dto.newValues()).containsEntry("active", true);
    }
}
