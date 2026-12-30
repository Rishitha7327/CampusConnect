package com.campusconnect.workspace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.workspace.dto.MeetingRescheduleRequest;
import com.campusconnect.workspace.dto.MeetingResponse;
import com.campusconnect.workspace.port.meeting.MeetingReminderSchedulingPort;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class WorkspaceMeetingLifecycleTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final OpportunitySkillsRepository opportunitySkillsRepository =
            mock(OpportunitySkillsRepository.class);
    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final MeetingReminderSchedulingPort meetingReminderSchedulingPort =
            mock(MeetingReminderSchedulingPort.class);
    private final WorkspaceService service = new WorkspaceService(
            jdbc,
            opportunitySkillsRepository,
            notificationEventPort,
            meetingReminderSchedulingPort);

    private MeetingResponse meeting(long meetingId, long slotId, String status) {
        return new MeetingResponse(
                meetingId, slotId, 20L, "Dr. Rao", 10L, "Asha",
                LocalDate.of(2027, 1, 10), LocalTime.of(10, 0), LocalTime.of(10, 30),
                "Block A", "Project review", "Thesis outline", status,
                LocalDateTime.of(2026, 12, 30, 9, 0), null, null);
    }

    @Test
    void studentCancellingApprovedMeetingReleasesBookingCancelsRemindersAndNotifiesFaculty() {
        MeetingResponse approved = meeting(5L, 100L, "APPROVED");
        MeetingResponse cancelled = meeting(5L, 100L, "CANCELLED");

        when(jdbc.queryForObject(contains("student_profiles"), eq(Long.class), eq(10L))).thenReturn(1L);
        when(jdbc.query(contains("where mr.meeting_id = ? and mr.student_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(10L)))
                .thenReturn(List.of(approved));
        when(jdbc.queryForObject(contains("where mr.meeting_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L)))
                .thenReturn(cancelled);

        MeetingResponse result = service.cancelStudentMeeting(10L, 5L, "Schedule conflict");

        assertThat(result.status()).isEqualTo("CANCELLED");
        verify(jdbc).update("delete from meeting_bookings where meeting_id = ?", 5L);
        verify(meetingReminderSchedulingPort).schedule(5L);
        ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(notificationEventPort).create(event.capture());
        assertThat(event.getValue().recipientUserId()).isEqualTo(20L);
        assertThat(event.getValue().title()).isEqualTo("Meeting cancelled");
    }

    @Test
    void facultyCancellingPendingMeetingThrowsConflict() {
        MeetingResponse pending = meeting(5L, 100L, "PENDING");
        when(jdbc.query(contains("where mr.meeting_id = ? and mr.faculty_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(20L)))
                .thenReturn(List.of(pending));

        assertThatThrownBy(() -> service.cancelFacultyMeeting(20L, 5L, "Cannot attend"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("MEETING_NOT_CANCELLABLE");
    }

    @Test
    void facultyCancellingApprovedMeetingReleasesBookingCancelsRemindersAndNotifiesStudent() {
        MeetingResponse approved = meeting(5L, 100L, "APPROVED");
        MeetingResponse cancelled = meeting(5L, 100L, "CANCELLED");

        when(jdbc.query(contains("where mr.meeting_id = ? and mr.faculty_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(20L)))
                .thenReturn(List.of(approved));
        when(jdbc.queryForObject(contains("where mr.meeting_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L)))
                .thenReturn(cancelled);

        MeetingResponse result = service.cancelFacultyMeeting(20L, 5L, "Emergency meeting");

        assertThat(result.status()).isEqualTo("CANCELLED");
        verify(jdbc).update("delete from meeting_bookings where meeting_id = ?", 5L);
        verify(meetingReminderSchedulingPort).schedule(5L);
        ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(notificationEventPort).create(event.capture());
        assertThat(event.getValue().recipientUserId()).isEqualTo(10L);
    }

    @Test
    void studentReschedulingToSameSlotThrowsConflict() {
        MeetingResponse pending = meeting(5L, 100L, "PENDING");
        when(jdbc.queryForObject(contains("student_profiles"), eq(Long.class), eq(10L))).thenReturn(1L);
        when(jdbc.query(contains("where mr.meeting_id = ? and mr.student_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(10L)))
                .thenReturn(List.of(pending));

        assertThatThrownBy(() -> service.rescheduleStudentMeeting(
                10L, 5L, new MeetingRescheduleRequest(100L, "Same slot")))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("MEETING_SLOT_UNCHANGED");
    }

    @Test
    void studentReschedulingApprovedMeetingMovesToPendingAndNotifiesFaculty() {
        MeetingResponse approved = meeting(5L, 100L, "APPROVED");
        MeetingResponse rescheduled = meeting(5L, 101L, "PENDING");

        when(jdbc.queryForObject(contains("student_profiles"), eq(Long.class), eq(10L))).thenReturn(1L);
        when(jdbc.query(contains("where mr.meeting_id = ? and mr.student_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(10L)))
                .thenReturn(List.of(approved));
        when(jdbc.query(contains("from faculty_availability_slots s"),
                ArgumentMatchers.<RowMapper<Long>>any(), eq(101L), eq(20L)))
                .thenReturn(List.of(101L));
        when(jdbc.queryForObject(contains("meeting_bookings"), eq(Long.class), eq(101L)))
                .thenReturn(0L);
        when(jdbc.queryForObject(contains("ms.code = 'PENDING'"), eq(Long.class), eq(101L)))
                .thenReturn(0L);
        when(jdbc.queryForObject(contains("where mr.meeting_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L)))
                .thenReturn(rescheduled);

        MeetingResponse result = service.rescheduleStudentMeeting(
                10L, 5L, new MeetingRescheduleRequest(101L, "Need afternoon slot"));

        assertThat(result.slotId()).isEqualTo(101L);
        assertThat(result.status()).isEqualTo("PENDING");
        verify(jdbc).update("delete from meeting_bookings where meeting_id = ?", 5L);
        verify(meetingReminderSchedulingPort).schedule(5L);
        verify(notificationEventPort).create(any(NotificationEvent.class));
    }

    @Test
    void facultyReschedulingApprovedMeetingRebooksAndSchedulesReminders() {
        MeetingResponse approved = meeting(5L, 100L, "APPROVED");
        MeetingResponse rescheduled = meeting(5L, 101L, "APPROVED");

        when(jdbc.query(contains("where mr.meeting_id = ? and mr.faculty_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L), eq(20L)))
                .thenReturn(List.of(approved));
        when(jdbc.query(contains("from faculty_availability_slots s"),
                ArgumentMatchers.<RowMapper<Long>>any(), eq(101L), eq(20L)))
                .thenReturn(List.of(101L));
        when(jdbc.queryForObject(contains("meeting_bookings"), eq(Long.class), eq(101L)))
                .thenReturn(0L);
        when(jdbc.queryForObject(contains("ms.code = 'PENDING'"), eq(Long.class), eq(101L)))
                .thenReturn(0L);
        when(jdbc.queryForObject(contains("where mr.meeting_id = ?"),
                ArgumentMatchers.<RowMapper<MeetingResponse>>any(), eq(5L)))
                .thenReturn(rescheduled);

        MeetingResponse result = service.rescheduleFacultyMeeting(
                20L, 5L, new MeetingRescheduleRequest(101L, "Moved to lab hours"));

        assertThat(result.slotId()).isEqualTo(101L);
        assertThat(result.status()).isEqualTo("APPROVED");
        verify(jdbc).update("delete from meeting_bookings where meeting_id = ?", 5L);
        verify(jdbc).update(contains("insert into meeting_bookings"), eq(101L), eq(5L));
        verify(meetingReminderSchedulingPort).schedule(5L);
        verify(notificationEventPort).create(any(NotificationEvent.class));
    }
}
