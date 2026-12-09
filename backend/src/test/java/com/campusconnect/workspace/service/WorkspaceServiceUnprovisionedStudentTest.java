package com.campusconnect.workspace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.workspace.port.meeting.MeetingReminderSchedulingPort;
import com.campusconnect.workspace.dto.ApplicationResponse;
import com.campusconnect.workspace.dto.MeetingResponse;
import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.dto.StudentDashboardResponse;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class WorkspaceServiceUnprovisionedStudentTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final OpportunitySkillsRepository opportunitySkillsRepository =
            mock(OpportunitySkillsRepository.class);
    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final MeetingReminderSchedulingPort meetingReminderSchedulingPort =
            mock(MeetingReminderSchedulingPort.class);
    private final WorkspaceService service =
            new WorkspaceService(
                    jdbc,
                    opportunitySkillsRepository,
                    notificationEventPort,
                    meetingReminderSchedulingPort);

    @Test
    void buildsDashboardFromTheUserWhenAcademicProfileIsMissing() {
        when(jdbc.queryForObject(anyString(), eq(Integer.class), eq(42L))).thenReturn(18);
        when(jdbc.queryForObject(anyString(), eq(Long.class), ArgumentMatchers.<Object[]>any()))
                .thenReturn(0L);
        when(jdbc.query(anyString(),
                ArgumentMatchers.<RowMapper<Map<String, Object>>>any(),
                eq(42L)))
                .thenReturn(List.of());

        StudentDashboardResponse response = service.studentDashboard(42L);

        assertThat(response.profileCompletionPercentage()).isEqualTo(18);
        assertThat(response.activeFacultyCount()).isZero();
        assertThat(response.availableOpportunityCount()).isZero();
        assertThat(response.applicationCount()).isZero();
        assertThat(response.applicationsByStatus()).isEmpty();
        ArgumentCaptor<String> query = ArgumentCaptor.forClass(String.class);
        verify(jdbc).queryForObject(query.capture(), eq(Integer.class), eq(42L));
        assertThat(query.getValue()).contains("from users u", "left join student_profiles st");
    }

    @Test
    void listsOnlyOpportunitiesAvailableToTheStudentWhenNoDepartmentIsAssigned() {
        when(jdbc.query(anyString(),
                ArgumentMatchers.<RowMapper<OpportunityResponse>>any(),
                eq(42L)))
                .thenReturn(List.of());

        assertThat(service.listOpportunities(42L)).isEmpty();

        ArgumentCaptor<String> query = ArgumentCaptor.forClass(String.class);
        verify(jdbc).query(query.capture(),
                ArgumentMatchers.<RowMapper<OpportunityResponse>>any(),
                eq(42L));
        assertThat(query.getValue())
                .contains("o.department_id is null")
                .contains("select department_id from student_profiles where user_id = ?");
    }

    @Test
    void returnsAnEmptyApplicationListWhenTheStudentHasNoAcademicProfile() {
        when(jdbc.query(anyString(),
                ArgumentMatchers.<RowMapper<ApplicationResponse>>any(),
                eq(42L)))
                .thenReturn(List.of());

        assertThat(service.listApplications(42L)).isEmpty();
        verify(jdbc).query(anyString(),
                ArgumentMatchers.<RowMapper<ApplicationResponse>>any(),
                eq(42L));
    }

    @Test
    void returnsAnEmptyMeetingListWhenTheStudentHasNoAcademicProfile() {
        when(jdbc.query(anyString(),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(),
                eq(42L)))
                .thenReturn(List.of());

        assertThat(service.listStudentMeetings(42L)).isEmpty();
        verify(jdbc).query(anyString(),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(),
                eq(42L));
    }

    @Test
    void stillRequiresProvisioningBeforeCreatingAnApplication() {
        when(jdbc.queryForObject(anyString(), eq(Long.class), eq(42L))).thenReturn(0L);

        assertThatThrownBy(() -> service.apply(42L, 9L, ""))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("code")
                .isEqualTo("STUDENT_PROFILE_NOT_FOUND");
    }
}
