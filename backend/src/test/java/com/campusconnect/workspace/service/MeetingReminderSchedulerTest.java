package com.campusconnect.workspace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ParameterizedPreparedStatementSetter;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.annotation.Transactional;

class MeetingReminderSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-03-04T00:00:00Z");

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final NotificationEventPort notificationEventPort =
            mock(NotificationEventPort.class);

    @Test
    void schedulesBothParticipantsUsingCampusLocalTimeAndUtcDueTimes() {
        MeetingReminderScheduler scheduler = scheduler(List.of(1440, 60));
        MeetingReminderScheduler.MeetingData meeting = new MeetingReminderScheduler.MeetingData(
                81L,
                20L,
                "Student",
                30L,
                "Faculty",
                LocalDate.of(2026, 3, 5),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                "Room 12",
                "APPROVED");
        when(jdbcTemplate.query(
                anyString(),
                ArgumentMatchers.<RowMapper<MeetingReminderScheduler.MeetingData>>any(),
                eq(81L)))
                .thenReturn(List.of(meeting));

        scheduler.schedule(81L);

        ArgumentCaptor<List> entriesCaptor = ArgumentCaptor.forClass(List.class);
        verify(jdbcTemplate).batchUpdate(
                anyString(),
                entriesCaptor.capture(),
                eq(4),
                ArgumentMatchers
                        .<ParameterizedPreparedStatementSetter<MeetingReminderScheduler.ScheduleEntry>>any());
        List<?> entries = entriesCaptor.getValue();
        assertThat(entries).hasSize(4);
        MeetingReminderScheduler.ScheduleEntry first =
                (MeetingReminderScheduler.ScheduleEntry) entries.get(0);
        MeetingReminderScheduler.ScheduleEntry third =
                (MeetingReminderScheduler.ScheduleEntry) entries.get(2);
        assertThat(first.meetingStartLocal())
                .isEqualTo(LocalDateTime.of(2026, 3, 5, 10, 0));
        assertThat(first.scheduledAtUtc())
                .isEqualTo(LocalDateTime.of(2026, 3, 4, 4, 30));
        assertThat(third.scheduledAtUtc())
                .isEqualTo(LocalDateTime.of(2026, 3, 5, 3, 30));
        assertThat(entries)
                .extracting(entry -> ((MeetingReminderScheduler.ScheduleEntry) entry).recipientUserId())
                .containsExactly(20L, 30L, 20L, 30L);
    }

    @Test
    void doesNotScheduleRejectedMeetings() {
        MeetingReminderScheduler scheduler = scheduler(List.of(60));
        when(jdbcTemplate.query(
                anyString(),
                ArgumentMatchers.<RowMapper<MeetingReminderScheduler.MeetingData>>any(),
                eq(82L)))
                .thenReturn(List.of(new MeetingReminderScheduler.MeetingData(
                        82L,
                        20L,
                        "Student",
                        30L,
                        "Faculty",
                        LocalDate.of(2026, 3, 5),
                        LocalTime.of(10, 0),
                        LocalTime.of(10, 30),
                        null,
                        "REJECTED")));

        scheduler.schedule(82L);

        verify(jdbcTemplate, never()).batchUpdate(
                anyString(),
                ArgumentMatchers.<List<MeetingReminderScheduler.ScheduleEntry>>any(),
                eq(2),
                ArgumentMatchers
                        .<ParameterizedPreparedStatementSetter<MeetingReminderScheduler.ScheduleEntry>>any());
        ArgumentCaptor<String> cancellationSql = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).update(cancellationSql.capture(), any(Object[].class));
        assertThat(cancellationSql.getValue())
                .contains("delivery_status = 'CANCELLED'")
                .contains("status.code <> 'APPROVED'")
                .contains("meeting_start_local <>");
    }

    @Test
    void reminderEventIsRecipientSpecificAndContainsOnlyNecessaryDetails() {
        MeetingReminderScheduler.ReminderData reminder =
                new MeetingReminderScheduler.ReminderData(
                        2L,
                        81L,
                        20L,
                        60,
                        LocalDateTime.of(2026, 3, 5, 10, 0),
                        20L,
                        "Student",
                        30L,
                        "Faculty",
                        LocalDate.of(2026, 3, 5),
                        LocalTime.of(10, 0),
                        LocalTime.of(10, 30),
                        "Room 12");

        NotificationEvent event = reminder.toEvent();

        assertThat(event.type()).isEqualTo(NotificationKind.MEETING);
        assertThat(event.recipientUserId()).isEqualTo(20L);
        assertThat(event.idempotencyKey())
                .isEqualTo("meeting:81:reminder:60:2026-03-05T10:00:20");
        assertThat(event.emailTemplateType()).isEqualTo(NotificationEmailTemplate.MEETING_REMINDER);
        assertThat(event.actionUrl()).isEqualTo("/student/meetings");
        assertThat(event.emailDetails()).isEqualTo(Map.of(
                "Meeting with", "Faculty",
                "Date", "2026-03-05",
                "Time", "10:00 - 10:30",
                "Location", "Room 12"));
        assertThat(event.message()).doesNotContain("private", "purpose", "details");
    }

    @Test
    void dueDispatchUsesDatabaseLocksAndLeavesUnclaimedRowsForRestartRecovery() throws Exception {
        MeetingReminderScheduler scheduler = scheduler(List.of(60));
        LocalDateTime nowUtc = LocalDateTime.ofInstant(NOW, ZoneOffset.UTC);
        when(jdbcTemplate.query(
                anyString(),
                ArgumentMatchers.<RowMapper<Long>>any(),
                eq(nowUtc),
                eq(100)))
                .thenReturn(List.of());

        scheduler.dispatchDueReminders();

        ArgumentCaptor<String> dueQuery = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(
                dueQuery.capture(),
                ArgumentMatchers.<RowMapper<Long>>any(),
                eq(nowUtc),
                eq(100));
        assertThat(dueQuery.getValue())
                .contains("delivery_status = 'PENDING'")
                .contains("for update skip locked");
        assertThat(MeetingReminderScheduler.class
                .getMethod("dispatchDueReminders")
                .getAnnotation(Transactional.class))
                .isNotNull();
    }

    private MeetingReminderScheduler scheduler(List<Integer> intervals) {
        return new MeetingReminderScheduler(
                jdbcTemplate,
                notificationEventPort,
                ZoneId.of("Asia/Kolkata"),
                intervals,
                100,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
