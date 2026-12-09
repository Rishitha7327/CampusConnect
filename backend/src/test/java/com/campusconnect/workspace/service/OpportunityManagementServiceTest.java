package com.campusconnect.workspace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.workspace.dto.OpportunityCreateRequest;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class OpportunityManagementServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final OpportunitySkillsRepository skillsRepository =
            mock(OpportunitySkillsRepository.class);
    private final AuditPort auditPort = mock(AuditPort.class);
    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final OpportunityManagementService service =
            new OpportunityManagementService(jdbc, skillsRepository, auditPort, notificationEventPort);

    @Test
    void hidesApplicationsWhenFacultyDoesNotOwnTheOpportunity() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class)))
                .thenReturn(0L);

        assertThatThrownBy(() -> service.listApplications(24L, "FACULTY", 301L))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("code")
                .isEqualTo("OPPORTUNITY_NOT_FOUND");
    }

    @Test
    void preventsFacultyFromPublishingForAnotherDepartment() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), any(Object[].class)))
                .thenReturn(1L);
        when(jdbc.query(
                org.mockito.ArgumentMatchers.contains("select fp.department_id"),
                org.mockito.ArgumentMatchers.<RowMapper<Integer>>any(),
                eq(24L)))
                .thenReturn(List.of(7));

        OpportunityCreateRequest request = new OpportunityCreateRequest(
                "INTERNSHIP",
                "Research assistant",
                "Campus Lab",
                9,
                null,
                null,
                null,
                false,
                null,
                "INR",
                null,
                null,
                null,
                List.of());

        assertThatThrownBy(() -> service.createOpportunity(
                        24L, "faculty@example.test", "FACULTY", request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.getCode()).isEqualTo("OPPORTUNITY_DEPARTMENT_FORBIDDEN");
                });

        verify(jdbc, never()).update(anyString(), any(Object[].class));
        verify(auditPort, never()).record(any());
    }
}
