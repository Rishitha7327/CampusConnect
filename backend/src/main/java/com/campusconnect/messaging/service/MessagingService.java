package com.campusconnect.messaging.service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.messaging.dto.ChatContactResponse;
import com.campusconnect.messaging.dto.ChatMessageResponse;
import com.campusconnect.messaging.dto.GroupMessageResponse;
import com.campusconnect.messaging.dto.SendGroupMessageRequest;
import com.campusconnect.messaging.dto.SendMessageRequest;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationKind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessagingService {

    private static final Duration ONLINE_THRESHOLD = Duration.ofMinutes(2);

    private final JdbcTemplate jdbc;
    private final NotificationEventPort notificationEventPort;

    public MessagingService(JdbcTemplate jdbc, NotificationEventPort notificationEventPort) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
    }

    @Transactional
    public void heartbeat(Long userId) {
        jdbc.update("""
                insert into user_presence (user_id, last_seen_at)
                values (?, current_timestamp)
                on duplicate key update last_seen_at = current_timestamp
                """, userId);
    }

    @Transactional(readOnly = true)
    public List<ChatContactResponse> listContacts(Long currentUserId, String role) {
        String safeRole = role == null ? "STUDENT" : role.toUpperCase();
        String targetFilter = switch (safeRole) {
            case "STUDENT" -> "r.code = 'FACULTY'";
            case "FACULTY" -> "r.code = 'STUDENT'";
            default -> "u.user_id <> ?";
        };
        String sql = """
                select u.user_id, u.name, r.code as role_code,
                       p.last_seen_at,
                       (select count(*) from chat_messages m
                        where m.sender_id = u.user_id
                          and m.recipient_id = ?
                          and m.is_read = 0) as unread_count
                from users u
                join roles r on r.role_id = u.role_id
                left join user_presence p on p.user_id = u.user_id
                where u.user_id <> ? and %s
                order by unread_count desc, p.last_seen_at desc, u.name
                limit 50
                """.formatted(targetFilter);
        Object[] args = "default".equals(safeRole) || (!"STUDENT".equals(safeRole) && !"FACULTY".equals(safeRole))
                ? new Object[] { currentUserId, currentUserId, currentUserId }
                : new Object[] { currentUserId, currentUserId };
        LocalDateTime now = LocalDateTime.now();
        return jdbc.query(sql, (rs, rowNum) -> {
            Timestamp ts = rs.getTimestamp("last_seen_at");
            LocalDateTime lastSeen = ts == null ? null : ts.toLocalDateTime();
            boolean online = lastSeen != null && Duration.between(lastSeen, now).compareTo(ONLINE_THRESHOLD) <= 0;
            return new ChatContactResponse(
                    rs.getLong("user_id"),
                    rs.getString("name"),
                    rs.getString("role_code"),
                    online,
                    rs.getLong("unread_count"),
                    lastSeen);
        }, args);
    }

    @Transactional
    public List<ChatMessageResponse> getConversation(Long currentUserId, Long otherUserId) {
        heartbeat(currentUserId);
        jdbc.update("""
                update chat_messages
                set is_read = 1, read_at = current_timestamp
                where sender_id = ? and recipient_id = ? and is_read = 0
                """, otherUserId, currentUserId);
        return jdbc.query("""
                select message_id, sender_id, recipient_id, body,
                       attachment_name, attachment_mime, attachment_base64,
                       is_read, read_at, created_at
                from chat_messages
                where (sender_id = ? and recipient_id = ?)
                   or (sender_id = ? and recipient_id = ?)
                order by created_at asc, message_id asc
                limit 200
                """, (rs, rowNum) -> {
            Timestamp readTs = rs.getTimestamp("read_at");
            Timestamp createdTs = rs.getTimestamp("created_at");
            return new ChatMessageResponse(
                    rs.getLong("message_id"),
                    rs.getLong("sender_id"),
                    rs.getLong("recipient_id"),
                    rs.getString("body"),
                    rs.getString("attachment_name"),
                    rs.getString("attachment_mime"),
                    rs.getString("attachment_base64"),
                    rs.getInt("is_read") != 0,
                    readTs == null ? null : readTs.toLocalDateTime(),
                    createdTs == null ? LocalDateTime.now() : createdTs.toLocalDateTime());
        }, currentUserId, otherUserId, otherUserId, currentUserId);
    }

    @Transactional
    public ChatMessageResponse sendMessage(Long senderId, SendMessageRequest request) {
        heartbeat(senderId);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    insert into chat_messages
                        (sender_id, recipient_id, body, attachment_name, attachment_mime, attachment_base64)
                    values (?, ?, ?, ?, ?, ?)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, senderId);
            ps.setLong(2, request.recipientId());
            ps.setString(3, request.body().trim());
            ps.setString(4, blankToNull(request.attachmentName()));
            ps.setString(5, blankToNull(request.attachmentMime()));
            ps.setString(6, blankToNull(request.attachmentBase64()));
            return ps;
        }, keyHolder);
        Number id = keyHolder.getKey();
        long messageId = id == null ? 0L : id.longValue();

        if (messageId > 0) {
            notificationEventPort.create(new NotificationEvent(
                    "message:" + messageId + ":recipient:" + request.recipientId(),
                    request.recipientId(),
                    NotificationKind.MEETING,
                    "New message",
                    "You received a new message in CampusConnect.",
                    "MESSAGE",
                    messageId,
                    "/student/messages",
                    NotificationEmailTemplate.MEETING_STATUS_UPDATE,
                    "Open messages",
                    Map.of()));
        }

        return new ChatMessageResponse(
                messageId,
                senderId,
                request.recipientId(),
                request.body().trim(),
                blankToNull(request.attachmentName()),
                blankToNull(request.attachmentMime()),
                blankToNull(request.attachmentBase64()),
                false,
                null,
                LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<GroupMessageResponse> listGroupMessages(Integer departmentId) {
        return jdbc.query("""
                select gm.group_message_id, gm.department_id, gm.sender_id,
                       u.name as sender_name, r.code as sender_role,
                       gm.body, gm.is_announcement, gm.created_at
                from department_group_messages gm
                join users u on u.user_id = gm.sender_id
                join roles r on r.role_id = u.role_id
                where gm.department_id = ?
                order by gm.created_at asc, gm.group_message_id asc
                limit 200
                """, (rs, rowNum) -> {
            Timestamp createdTs = rs.getTimestamp("created_at");
            return new GroupMessageResponse(
                    rs.getLong("group_message_id"),
                    rs.getInt("department_id"),
                    rs.getLong("sender_id"),
                    rs.getString("sender_name"),
                    rs.getString("sender_role"),
                    rs.getString("body"),
                    rs.getInt("is_announcement") != 0,
                    createdTs == null ? LocalDateTime.now() : createdTs.toLocalDateTime());
        }, departmentId);
    }

    @Transactional
    public GroupMessageResponse sendGroupMessage(Long senderId, String role, SendGroupMessageRequest request) {
        heartbeat(senderId);
        boolean canAnnounce = "FACULTY".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
        boolean announcement = canAnnounce && Boolean.TRUE.equals(request.announcement());
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    insert into department_group_messages
                        (department_id, sender_id, body, is_announcement)
                    values (?, ?, ?, ?)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, request.departmentId());
            ps.setLong(2, senderId);
            ps.setString(3, request.body().trim());
            ps.setInt(4, announcement ? 1 : 0);
            return ps;
        }, keyHolder);
        long id = keyHolder.getKey() == null ? 0L : keyHolder.getKey().longValue();
        String senderName = jdbc.queryForObject(
                "select name from users where user_id = ?", String.class, senderId);
        return new GroupMessageResponse(
                id,
                request.departmentId(),
                senderId,
                senderName == null ? "User" : senderName,
                role == null ? "STUDENT" : role.toUpperCase(),
                request.body().trim(),
                announcement,
                LocalDateTime.now());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
