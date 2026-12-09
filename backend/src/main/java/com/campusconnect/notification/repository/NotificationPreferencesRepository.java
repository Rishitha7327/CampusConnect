package com.campusconnect.notification.repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.notification.dto.NotificationPreferencesResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationPreferencesRepository {

    private static final RowMapper<NotificationPreferencesResponse> PREFERENCES_ROW_MAPPER =
            (resultSet, rowNumber) -> new NotificationPreferencesResponse(
                    resultSet.getBoolean("in_app_enabled"),
                    resultSet.getBoolean("email_enabled"),
                    resultSet.getBoolean("meeting_emails_enabled"),
                    resultSet.getBoolean("announcement_emails_enabled"),
                    resultSet.getBoolean("internship_emails_enabled"),
                    resultSet.getBoolean("academic_emails_enabled"),
                    resultSet.getBoolean("account_emails_enabled"));

    private final JdbcTemplate jdbcTemplate;

    public NotificationPreferencesRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public NotificationPreferencesResponse findForUser(long userId) {
        List<NotificationPreferencesResponse> rows = jdbcTemplate.query(
                """
                select in_app_enabled, email_enabled, meeting_emails_enabled,
                       announcement_emails_enabled, internship_emails_enabled,
                       academic_emails_enabled, account_emails_enabled
                from notification_preferences
                where user_id = ?
                """,
                PREFERENCES_ROW_MAPPER,
                userId);
        return rows.isEmpty() ? NotificationPreferencesResponse.defaults() : rows.get(0);
    }

    public Map<Long, NotificationPreferencesResponse> findForUsers(
            Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        String placeholders = String.join(
                ", ", java.util.Collections.nCopies(userIds.size(), "?"));
        Map<Long, NotificationPreferencesResponse> preferences = new LinkedHashMap<>();
        jdbcTemplate.query(
                """
                select user_id, in_app_enabled, email_enabled, meeting_emails_enabled,
                       announcement_emails_enabled, internship_emails_enabled,
                       academic_emails_enabled, account_emails_enabled
                from notification_preferences
                where user_id in (%s)
                """.formatted(placeholders),
                (RowCallbackHandler) resultSet -> {
                    preferences.put(
                            resultSet.getLong("user_id"),
                            PREFERENCES_ROW_MAPPER.mapRow(resultSet, 0));
                },
                userIds.toArray());
        for (Long userId : userIds) {
            preferences.putIfAbsent(
                    Objects.requireNonNull(userId, "userId must not be null"),
                    NotificationPreferencesResponse.defaults());
        }
        return Map.copyOf(preferences);
    }

    public void save(long userId, NotificationPreferencesResponse preferences) {
        jdbcTemplate.update(
                """
                insert into notification_preferences (
                    user_id,
                    in_app_enabled,
                    email_enabled,
                    meeting_emails_enabled,
                    announcement_emails_enabled,
                    internship_emails_enabled,
                    academic_emails_enabled,
                    account_emails_enabled
                ) values (?, ?, ?, ?, ?, ?, ?, ?) as new_preferences
                on duplicate key update
                    in_app_enabled = new_preferences.in_app_enabled,
                    email_enabled = new_preferences.email_enabled,
                    meeting_emails_enabled = new_preferences.meeting_emails_enabled,
                    announcement_emails_enabled = new_preferences.announcement_emails_enabled,
                    internship_emails_enabled = new_preferences.internship_emails_enabled,
                    academic_emails_enabled = new_preferences.academic_emails_enabled,
                    account_emails_enabled = new_preferences.account_emails_enabled
                """,
                userId,
                preferences.inAppEnabled(),
                preferences.emailEnabled(),
                preferences.meetingEmailsEnabled(),
                preferences.announcementEmailsEnabled(),
                preferences.internshipEmailsEnabled(),
                preferences.academicEmailsEnabled(),
                preferences.accountEmailsEnabled());
    }
}
