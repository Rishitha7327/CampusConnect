package com.campusconnect.workspace.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.workspace.port.meeting.MeetingReminderSchedulingPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MeetingReminderScheduler implements MeetingReminderSchedulingPort {

    private static final int RECONCILE_BATCH_SIZE = 200;
    private static final RowMapper<MeetingData> MEETING_ROW_MAPPER =
            MeetingReminderScheduler::mapMeeting;
    private static final RowMapper<ReminderData> REMINDER_ROW_MAPPER =
            MeetingReminderScheduler::mapReminder;

    private final JdbcTemplate jdbcTemplate;
    private final NotificationEventPort notificationEventPort;
    private final ZoneId meetingTimeZone;
    private final List<Integer> reminderIntervalsMinutes;
    private final int batchSize;
    private final Clock clock;

    @Autowired
    public MeetingReminderScheduler(
            JdbcTemplate jdbcTemplate,
            NotificationEventPort notificationEventPort,
            @Value("${campusconnect.meetings.reminder-time-zone:Asia/Kolkata}") String timeZone,
            @Value("${campusconnect.meetings.reminder-intervals-minutes:1440,60}") String intervals,
            @Value("${campusconnect.meetings.reminder-batch-size:100}") int batchSize) {
        this(
                jdbcTemplate,
                notificationEventPort,
                ZoneId.of(timeZone),
                parseIntervals(intervals),
                batchSize,
                Clock.systemUTC());
    }

    MeetingReminderScheduler(
            JdbcTemplate jdbcTemplate,
            NotificationEventPort notificationEventPort,
            ZoneId meetingTimeZone,
            List<Integer> reminderIntervalsMinutes,
            int batchSize,
            Clock clock) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate must not be null");
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
        this.meetingTimeZone = Objects.requireNonNull(
                meetingTimeZone, "meetingTimeZone must not be null");
        this.reminderIntervalsMinutes = List.copyOf(reminderIntervalsMinutes);
        if (this.reminderIntervalsMinutes.isEmpty()
                || this.reminderIntervalsMinutes.stream().anyMatch(value -> value <= 0 || value > 43_200)
                || new LinkedHashSet<>(this.reminderIntervalsMinutes).size()
                        != this.reminderIntervalsMinutes.size()
                || batchSize < 1
                || batchSize > 500) {
            throw new IllegalArgumentException("Meeting reminder settings are outside supported limits.");
        }
        this.batchSize = batchSize;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    @Transactional
    public void schedule(long meetingId) {
        MeetingData meeting = findMeeting(meetingId);
        if (meeting == null) {
            return;
        }
        cancelObsoleteReminders(meetingId);
        if (!"APPROVED".equals(meeting.status())) {
            return;
        }
        scheduleCurrentOccurrence(meeting);
    }

    @Scheduled(fixedDelayString = "${campusconnect.meetings.reminder-reconcile-interval-ms:60000}")
    @Transactional
    public void reconcileUpcomingMeetings() {
        cancelObsoleteReminders();
        LocalDateTime campusNow = LocalDateTime.ofInstant(clock.instant(), meetingTimeZone);
        long afterMeetingId = 0;
        String intervalPlaceholders = String.join(
                ", ", java.util.Collections.nCopies(reminderIntervalsMinutes.size(), "?"));
        while (true) {
            List<MeetingData> meetings = jdbcTemplate.query(
                    """
                    select mr.meeting_id, mr.student_id, student.name as student_name,
                           mr.faculty_id, faculty.name as faculty_name,
                           slot.slot_date, slot.start_time, slot.end_time,
                           slot.location_note, ms.code as meeting_status
                    from meeting_requests mr
                    join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                    join faculty_availability_slots slot on slot.slot_id = mr.slot_id
                    join users student on student.user_id = mr.student_id
                    join users faculty on faculty.user_id = mr.faculty_id
                    where ms.code = 'APPROVED'
                      and timestamp(slot.slot_date, slot.start_time) > ?
                      and mr.meeting_id > ?
                      and (
                          select count(*)
                          from meeting_reminder_deliveries reminder
                          where reminder.meeting_id = mr.meeting_id
                            and reminder.meeting_start_local =
                                timestamp(slot.slot_date, slot.start_time)
                            and reminder.reminder_interval_minutes in (%s)
                            and (
                                reminder.delivery_status <> 'CANCELLED'
                                or reminder.scheduled_at_utc <= ?
                            )
                      ) < ?
                    order by mr.meeting_id
                    limit ?
                    """.formatted(intervalPlaceholders),
                    MEETING_ROW_MAPPER,
                    reconciliationParameters(campusNow, afterMeetingId));
            if (meetings.isEmpty()) {
                return;
            }
            List<ScheduleEntry> entries = new ArrayList<>();
            for (MeetingData meeting : meetings) {
                if ("APPROVED".equals(meeting.status())) {
                    entries.addAll(buildScheduleEntries(meeting));
                }
            }
            insertScheduleEntries(entries);
            afterMeetingId = meetings.getLast().meetingId();
            if (meetings.size() < RECONCILE_BATCH_SIZE) {
                return;
            }
        }
    }

    @Scheduled(fixedDelayString = "${campusconnect.meetings.reminder-dispatch-interval-ms:15000}")
    @Transactional
    public void dispatchDueReminders() {
        LocalDateTime nowUtc = utcDateTime(clock.instant());
        List<Long> reminderIds = jdbcTemplate.query(
                """
                select reminder.reminder_id
                from meeting_reminder_deliveries reminder
                join meeting_requests meeting on meeting.meeting_id = reminder.meeting_id
                join meeting_statuses status
                  on status.meeting_status_id = meeting.meeting_status_id
                join faculty_availability_slots slot on slot.slot_id = meeting.slot_id
                where reminder.delivery_status = 'PENDING'
                  and reminder.scheduled_at_utc <= ?
                  and status.code = 'APPROVED'
                  and reminder.meeting_start_local =
                      timestamp(slot.slot_date, slot.start_time)
                order by reminder.scheduled_at_utc, reminder.reminder_id
                limit ?
                for update skip locked
                """,
                (resultSet, rowNumber) -> resultSet.getLong("reminder_id"),
                nowUtc,
                batchSize);
        if (reminderIds.isEmpty()) {
            return;
        }
        List<ReminderData> reminders = findReminders(reminderIds);
        if (reminders.size() != reminderIds.size()) {
            throw new IllegalStateException(
                    "One or more locked meeting reminders no longer have meeting details.");
        }
        notificationEventPort.createAll(
                reminders.stream().map(ReminderData::toEvent).toList());
        String reminderPlaceholders = String.join(
                ", ", java.util.Collections.nCopies(reminders.size(), "?"));
        Object[] updateParameters = new Object[reminders.size() + 1];
        updateParameters[0] = nowUtc;
        for (int index = 0; index < reminders.size(); index++) {
            updateParameters[index + 1] = reminders.get(index).reminderId();
        }
        int updated = jdbcTemplate.update(
                """
                update meeting_reminder_deliveries
                set delivery_status = 'PROCESSED',
                    attempt_count = attempt_count + 1,
                    last_processed_at_utc = ?
                where delivery_status = 'PENDING'
                  and reminder_id in (%s)
                """.formatted(reminderPlaceholders),
                updateParameters);
        if (updated != reminders.size()) {
            throw new IllegalStateException(
                    "Locked meeting reminders could not all be marked as processed.");
        }
    }

    private void scheduleCurrentOccurrence(MeetingData meeting) {
        insertScheduleEntries(buildScheduleEntries(meeting));
    }

    private List<ScheduleEntry> buildScheduleEntries(MeetingData meeting) {
        LocalDateTime meetingStartLocal = LocalDateTime.of(meeting.slotDate(), meeting.startTime());
        Instant meetingStart = meetingStartLocal.atZone(meetingTimeZone).toInstant();
        Instant now = clock.instant();
        if (!meetingStart.isAfter(now)) {
            return List.of();
        }
        List<ScheduleEntry> entries = new ArrayList<>();
        for (int intervalMinutes : reminderIntervalsMinutes) {
            Instant scheduledAt = meetingStart.minusSeconds(intervalMinutes * 60L);
            LocalDateTime scheduledAtUtc = utcDateTime(scheduledAt);
            entries.add(new ScheduleEntry(
                    meeting.meetingId(),
                    meeting.studentId(),
                    intervalMinutes,
                    meetingStartLocal,
                    scheduledAtUtc,
                    scheduledAt.isAfter(now) ? "PENDING" : "CANCELLED"));
            entries.add(new ScheduleEntry(
                    meeting.meetingId(),
                    meeting.facultyId(),
                    intervalMinutes,
                    meetingStartLocal,
                    scheduledAtUtc,
                    scheduledAt.isAfter(now) ? "PENDING" : "CANCELLED"));
        }
        return entries;
    }

    private void insertScheduleEntries(List<ScheduleEntry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        jdbcTemplate.batchUpdate(
                """
                insert into meeting_reminder_deliveries (
                    meeting_id,
                    recipient_user_id,
                    reminder_interval_minutes,
                    meeting_start_local,
                    scheduled_at_utc,
                    delivery_status
                ) values (?, ?, ?, ?, ?, ?)
                on duplicate key update
                    scheduled_at_utc = if(
                        delivery_status = 'CANCELLED',
                        values(scheduled_at_utc),
                        scheduled_at_utc),
                    delivery_status = if(
                        delivery_status = 'CANCELLED',
                        values(delivery_status),
                        delivery_status)
                """,
                entries,
                entries.size(),
                (statement, entry) -> {
                    statement.setLong(1, entry.meetingId());
                    statement.setLong(2, entry.recipientUserId());
                    statement.setInt(3, entry.intervalMinutes());
                    statement.setObject(4, entry.meetingStartLocal());
                    statement.setObject(5, entry.scheduledAtUtc());
                    statement.setString(6, entry.deliveryStatus());
                });
    }

    private Object[] reconciliationParameters(LocalDateTime campusNow, long afterMeetingId) {
        List<Object> parameters = new ArrayList<>();
        parameters.add(campusNow);
        parameters.add(afterMeetingId);
        parameters.addAll(reminderIntervalsMinutes);
        parameters.add(utcDateTime(clock.instant()));
        parameters.add(reminderIntervalsMinutes.size() * 2);
        parameters.add(RECONCILE_BATCH_SIZE);
        return parameters.toArray();
    }

    private void cancelObsoleteReminders() {
        String intervalPlaceholders = String.join(
                ", ", java.util.Collections.nCopies(reminderIntervalsMinutes.size(), "?"));
        jdbcTemplate.update("""
                update meeting_reminder_deliveries reminder
                left join meeting_requests meeting on meeting.meeting_id = reminder.meeting_id
                left join meeting_statuses status
                  on status.meeting_status_id = meeting.meeting_status_id
                left join faculty_availability_slots slot on slot.slot_id = meeting.slot_id
                set reminder.delivery_status = 'CANCELLED'
                where reminder.delivery_status = 'PENDING'
                  and (
                      status.code is null
                      or status.code <> 'APPROVED'
                      or reminder.meeting_start_local <>
                          timestamp(slot.slot_date, slot.start_time)
                      or reminder.reminder_interval_minutes not in (%s)
                  )
                """.formatted(intervalPlaceholders),
                reminderIntervalsMinutes.toArray());
    }

    private void cancelObsoleteReminders(long meetingId) {
        String intervalPlaceholders = String.join(
                ", ", java.util.Collections.nCopies(reminderIntervalsMinutes.size(), "?"));
        Object[] parameters = new Object[reminderIntervalsMinutes.size() + 1];
        parameters[0] = meetingId;
        for (int index = 0; index < reminderIntervalsMinutes.size(); index++) {
            parameters[index + 1] = reminderIntervalsMinutes.get(index);
        }
        jdbcTemplate.update(
                """
                update meeting_reminder_deliveries reminder
                join meeting_requests meeting on meeting.meeting_id = reminder.meeting_id
                join meeting_statuses status
                  on status.meeting_status_id = meeting.meeting_status_id
                join faculty_availability_slots slot on slot.slot_id = meeting.slot_id
                set reminder.delivery_status = 'CANCELLED'
                where reminder.meeting_id = ?
                  and reminder.delivery_status = 'PENDING'
                  and (
                      status.code <> 'APPROVED'
                      or reminder.meeting_start_local <>
                          timestamp(slot.slot_date, slot.start_time)
                      or reminder.reminder_interval_minutes not in (%s)
                  )
                """.formatted(intervalPlaceholders),
                parameters);
    }

    private MeetingData findMeeting(long meetingId) {
        List<MeetingData> meetings = jdbcTemplate.query(
                """
                select meeting.meeting_id, meeting.student_id, student.name as student_name,
                       meeting.faculty_id, faculty.name as faculty_name,
                       slot.slot_date, slot.start_time, slot.end_time, slot.location_note,
                       status.code as meeting_status
                from meeting_requests meeting
                join meeting_statuses status
                  on status.meeting_status_id = meeting.meeting_status_id
                join faculty_availability_slots slot on slot.slot_id = meeting.slot_id
                join users student on student.user_id = meeting.student_id
                join users faculty on faculty.user_id = meeting.faculty_id
                where meeting.meeting_id = ?
                """,
                MEETING_ROW_MAPPER,
                meetingId);
        return meetings.isEmpty() ? null : meetings.getFirst();
    }

    private List<ReminderData> findReminders(List<Long> reminderIds) {
        String placeholders = String.join(
                ", ", java.util.Collections.nCopies(reminderIds.size(), "?"));
        return jdbcTemplate.query(
                """
                select reminder.reminder_id, reminder.meeting_id,
                       reminder.recipient_user_id, reminder.reminder_interval_minutes,
                       reminder.meeting_start_local, meeting.student_id,
                       student.name as student_name, meeting.faculty_id,
                       faculty.name as faculty_name, slot.slot_date, slot.start_time,
                       slot.end_time, slot.location_note
                from meeting_reminder_deliveries reminder
                join meeting_requests meeting on meeting.meeting_id = reminder.meeting_id
                join faculty_availability_slots slot on slot.slot_id = meeting.slot_id
                join users student on student.user_id = meeting.student_id
                join users faculty on faculty.user_id = meeting.faculty_id
                where reminder.reminder_id in (%s)
                order by reminder.reminder_id
                """.formatted(placeholders),
                REMINDER_ROW_MAPPER,
                reminderIds.toArray());
    }

    private static MeetingData mapMeeting(ResultSet resultSet, int rowNumber)
            throws SQLException {
        return new MeetingData(
                resultSet.getLong("meeting_id"),
                resultSet.getLong("student_id"),
                resultSet.getString("student_name"),
                resultSet.getLong("faculty_id"),
                resultSet.getString("faculty_name"),
                resultSet.getDate("slot_date").toLocalDate(),
                resultSet.getTime("start_time").toLocalTime(),
                resultSet.getTime("end_time").toLocalTime(),
                resultSet.getString("location_note"),
                resultSet.getString("meeting_status"));
    }

    private static ReminderData mapReminder(ResultSet resultSet, int rowNumber)
            throws SQLException {
        return new ReminderData(
                resultSet.getLong("reminder_id"),
                resultSet.getLong("meeting_id"),
                resultSet.getLong("recipient_user_id"),
                resultSet.getInt("reminder_interval_minutes"),
                resultSet.getTimestamp("meeting_start_local").toLocalDateTime(),
                resultSet.getLong("student_id"),
                resultSet.getString("student_name"),
                resultSet.getLong("faculty_id"),
                resultSet.getString("faculty_name"),
                resultSet.getDate("slot_date").toLocalDate(),
                resultSet.getTime("start_time").toLocalTime(),
                resultSet.getTime("end_time").toLocalTime(),
                resultSet.getString("location_note"));
    }

    private static List<Integer> parseIntervals(String value) {
        Objects.requireNonNull(value, "reminder intervals must not be null");
        try {
            return java.util.Arrays.stream(value.split(","))
                    .map(String::trim)
                    .map(Integer::parseInt)
                    .toList();
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Meeting reminder intervals must be comma-separated positive minutes.",
                    exception);
        }
    }

    private static LocalDateTime utcDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static String rolePath(boolean facultyRecipient) {
        return facultyRecipient ? "/faculty/meetings" : "/student/meetings";
    }

    record MeetingData(
            long meetingId,
            long studentId,
            String studentName,
            long facultyId,
            String facultyName,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String locationNote,
            String status) {
    }

    record ScheduleEntry(
            long meetingId,
            long recipientUserId,
            int intervalMinutes,
            LocalDateTime meetingStartLocal,
            LocalDateTime scheduledAtUtc,
            String deliveryStatus) {
    }

    record ReminderData(
            long reminderId,
            long meetingId,
            long recipientUserId,
            int intervalMinutes,
            LocalDateTime meetingStartLocal,
            long studentId,
            String studentName,
            long facultyId,
            String facultyName,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String locationNote) {

        NotificationEvent toEvent() {
            boolean facultyRecipient = recipientUserId == facultyId;
            String counterpart = facultyRecipient ? studentName : facultyName;
            StringBuilder eventMessage = new StringBuilder("Your confirmed meeting is coming up");
            if (intervalMinutes < 60) {
                eventMessage.append(" in ").append(intervalMinutes).append(" minutes.");
            } else if (intervalMinutes % 60 == 0) {
                eventMessage.append(" in ").append(intervalMinutes / 60).append(" hours.");
            } else {
                eventMessage.append(" in ").append(intervalMinutes).append(" minutes.");
            }
            Map<String, String> details = new java.util.LinkedHashMap<>();
            details.put("Meeting with", counterpart);
            details.put("Date", slotDate.toString());
            details.put("Time", startTime + " - " + endTime);
            if (locationNote != null && !locationNote.isBlank()) {
                details.put("Location", locationNote);
            }
            return new NotificationEvent(
                    "meeting:" + meetingId + ":reminder:" + intervalMinutes
                            + ":" + meetingStartLocal + ":" + recipientUserId,
                    recipientUserId,
                    NotificationKind.MEETING,
                    "Upcoming meeting",
                    eventMessage.toString(),
                    "MEETING",
                    meetingId,
                    rolePath(facultyRecipient),
                    NotificationEmailTemplate.MEETING_REMINDER,
                    "View meeting",
                    details);
        }
    }
}
