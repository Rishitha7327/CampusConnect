package com.campusconnect.announcement.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AnnouncementNotificationDispatchRepository {

    private final JdbcTemplate jdbcTemplate;

    public AnnouncementNotificationDispatchRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Long> findDueAnnouncementIds(LocalDateTime now, int batchSize) {
        return jdbcTemplate.query(
                """
                select announcement_id
                from announcement_notification_dispatches
                where dispatch_status = 'PENDING'
                  and scheduled_at <= ?
                order by scheduled_at, announcement_id
                limit ?
                """,
                (resultSet, rowNumber) -> resultSet.getLong("announcement_id"),
                now,
                batchSize);
    }

    public boolean claim(long announcementId, LocalDateTime now) {
        return jdbcTemplate.update(
                """
                update announcement_notification_dispatches
                set dispatch_status = 'PROCESSING'
                where announcement_id = ?
                  and dispatch_status = 'PENDING'
                  and scheduled_at <= ?
                """,
                announcementId,
                now) == 1;
    }

    public void markProcessed(long announcementId) {
        int updated = jdbcTemplate.update(
                """
                update announcement_notification_dispatches
                set dispatch_status = 'PROCESSED'
                where announcement_id = ?
                  and dispatch_status = 'PROCESSING'
                """,
                announcementId);
        if (updated != 1) {
            throw new IllegalStateException(
                    "The announcement notification dispatch could not be completed.");
        }
    }

    public void markProcessedOrInsert(long announcementId, LocalDateTime processedAt) {
        jdbcTemplate.update(
                """
                insert into announcement_notification_dispatches (
                    announcement_id, scheduled_at, dispatch_status
                ) values (?, ?, 'PROCESSED') as completed_dispatch
                on duplicate key update
                    scheduled_at = completed_dispatch.scheduled_at,
                    dispatch_status = 'PROCESSED'
                """,
                announcementId,
                processedAt);
    }

    public void schedulePending(long announcementId, LocalDateTime scheduledAt) {
        jdbcTemplate.update(
                """
                insert into announcement_notification_dispatches (
                    announcement_id, scheduled_at, dispatch_status
                ) values (?, ?, 'PENDING') as pending_dispatch
                on duplicate key update
                    scheduled_at = if(
                        dispatch_status in ('PENDING', 'CANCELLED'),
                        pending_dispatch.scheduled_at,
                        scheduled_at),
                    dispatch_status = if(
                        dispatch_status = 'CANCELLED',
                        'PENDING',
                        dispatch_status)
                """,
                announcementId,
                scheduledAt);
    }

    public void reschedulePending(long announcementId, LocalDateTime scheduledAt) {
        jdbcTemplate.update(
                """
                update announcement_notification_dispatches
                set scheduled_at = ?
                where announcement_id = ?
                  and dispatch_status = 'PENDING'
                """,
                scheduledAt,
                announcementId);
    }

    public void markPendingProcessed(long announcementId) {
        jdbcTemplate.update(
                """
                update announcement_notification_dispatches
                set dispatch_status = 'PROCESSED'
                where announcement_id = ?
                  and dispatch_status = 'PENDING'
                """,
                announcementId);
    }

    public void cancelPending(long announcementId) {
        jdbcTemplate.update(
                """
                update announcement_notification_dispatches
                set dispatch_status = 'CANCELLED'
                where announcement_id = ?
                  and dispatch_status = 'PENDING'
                """,
                announcementId);
    }
}
