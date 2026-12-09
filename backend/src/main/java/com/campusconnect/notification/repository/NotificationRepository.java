package com.campusconnect.notification.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

import com.campusconnect.notification.dto.NotificationResponse;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationKind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    private static final RowMapper<NotificationResponse> NOTIFICATION_ROW_MAPPER =
            NotificationRepository::mapNotification;

    private final JdbcTemplate jdbcTemplate;

    public NotificationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int createIfAbsent(NotificationEvent event, String eventKeyHash) {
        return jdbcTemplate.update(
                """
                insert into notifications (
                    event_key_hash,
                    recipient_user_id,
                    notification_type_id,
                    notification_status_id,
                    title,
                    body,
                    action_url,
                    entity_type,
                    entity_id
                )
                select ?, ?, notification_type.notification_type_id,
                       notification_status.notification_status_id, ?, ?, ?, ?, ?
                from notification_types notification_type
                join notification_statuses notification_status
                  on notification_status.code = 'UNREAD'
                where notification_type.code = ?
                on duplicate key update notification_id = notification_id
                """,
                eventKeyHash,
                event.recipientUserId(),
                event.title(),
                event.message(),
                event.actionUrl(),
                event.entityType(),
                event.entityId(),
                event.type().name());
    }

    public void createAllIfAbsent(
            List<NotificationEvent> events, List<String> eventKeyHashes) {
        if (events.isEmpty()) {
            return;
        }
        if (events.size() != eventKeyHashes.size()) {
            throw new IllegalArgumentException("Notification events and keys must have matching sizes.");
        }
        jdbcTemplate.batchUpdate(
                """
                insert into notifications (
                    event_key_hash,
                    recipient_user_id,
                    notification_type_id,
                    notification_status_id,
                    title,
                    body,
                    action_url,
                    entity_type,
                    entity_id
                )
                select ?, ?, notification_type.notification_type_id,
                       notification_status.notification_status_id, ?, ?, ?, ?, ?
                from notification_types notification_type
                join notification_statuses notification_status
                  on notification_status.code = 'UNREAD'
                where notification_type.code = ?
                on duplicate key update notification_id = notification_id
                """,
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(java.sql.PreparedStatement statement, int index)
                            throws java.sql.SQLException {
                        NotificationEvent event = events.get(index);
                        statement.setString(1, eventKeyHashes.get(index));
                        statement.setLong(2, event.recipientUserId());
                        statement.setString(3, event.title());
                        statement.setString(4, event.message());
                        statement.setString(5, event.actionUrl());
                        statement.setString(6, event.entityType());
                        if (event.entityId() == null) {
                            statement.setNull(7, java.sql.Types.BIGINT);
                        } else {
                            statement.setLong(7, event.entityId());
                        }
                        statement.setString(8, event.type().name());
                    }

                    @Override
                    public int getBatchSize() {
                        return events.size();
                    }
                });
    }

    public List<NotificationResponse> findForRecipient(
            long recipientUserId, int size, long offset) {
        return jdbcTemplate.query(
                """
                select n.notification_id, n.title, n.body, n.action_url,
                       n.entity_type, n.entity_id, n.created_at, n.read_at,
                       notification_type.code as type_code,
                       notification_status.code as status_code
                from notifications n
                join notification_types notification_type
                  on notification_type.notification_type_id = n.notification_type_id
                join notification_statuses notification_status
                  on notification_status.notification_status_id = n.notification_status_id
                where n.recipient_user_id = ?
                order by n.created_at desc, n.notification_id desc
                limit ? offset ?
                """,
                NOTIFICATION_ROW_MAPPER,
                recipientUserId,
                size,
                offset);
    }

    public long countForRecipient(long recipientUserId) {
        Long count = jdbcTemplate.queryForObject(
                "select count(*) from notifications where recipient_user_id = ?",
                Long.class,
                recipientUserId);
        return count == null ? 0 : count;
    }

    public long countUnreadForRecipient(long recipientUserId) {
        Long count = jdbcTemplate.queryForObject(
                """
                select count(*)
                from notifications notification
                join notification_statuses notification_status
                  on notification_status.notification_status_id =
                     notification.notification_status_id
                where notification.recipient_user_id = ?
                  and notification_status.code = 'UNREAD'
                """,
                Long.class,
                recipientUserId);
        return count == null ? 0 : count;
    }

    public int markRead(long recipientUserId, long notificationId) {
        return jdbcTemplate.update(
                """
                update notifications
                set notification_status_id = (
                        select notification_status_id
                        from notification_statuses
                        where code = 'READ'
                    ),
                    read_at = coalesce(read_at, current_timestamp)
                where recipient_user_id = ?
                  and notification_id = ?
                  and notification_status_id = (
                        select notification_status_id
                        from notification_statuses
                        where code = 'UNREAD'
                    )
                """,
                recipientUserId,
                notificationId);
    }

    public boolean existsForRecipient(long recipientUserId, long notificationId) {
        Integer found = jdbcTemplate.queryForObject(
                """
                select exists(
                    select 1 from notifications
                    where recipient_user_id = ? and notification_id = ?
                )
                """,
                Integer.class,
                recipientUserId,
                notificationId);
        return Integer.valueOf(1).equals(found);
    }

    public int markAllRead(long recipientUserId) {
        return jdbcTemplate.update(
                """
                update notifications
                set notification_status_id = (
                        select notification_status_id
                        from notification_statuses
                        where code = 'READ'
                    ),
                    read_at = coalesce(read_at, current_timestamp)
                where recipient_user_id = ?
                  and notification_status_id = (
                        select notification_status_id
                        from notification_statuses
                        where code = 'UNREAD'
                    )
                """,
                recipientUserId);
    }

    public int deleteForRecipient(long recipientUserId, long notificationId) {
        return jdbcTemplate.update(
                "delete from notifications where recipient_user_id = ? and notification_id = ?",
                recipientUserId,
                notificationId);
    }

    private static NotificationResponse mapNotification(ResultSet resultSet, int rowNumber)
            throws SQLException {
        Timestamp createdAt = resultSet.getTimestamp("created_at");
        Timestamp readAt = resultSet.getTimestamp("read_at");
        return new NotificationResponse(
                resultSet.getLong("notification_id"),
                resultSet.getString("title"),
                resultSet.getString("body") == null ? "" : resultSet.getString("body"),
                NotificationKind.valueOf(resultSet.getString("type_code")),
                resultSet.getString("entity_type"),
                resultSet.getObject("entity_id", Long.class),
                "READ".equals(resultSet.getString("status_code")),
                createdAt.toInstant(),
                readAt == null ? null : readAt.toInstant(),
                resultSet.getString("action_url"));
    }
}
