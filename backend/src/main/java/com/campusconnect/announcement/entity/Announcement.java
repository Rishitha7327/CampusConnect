package com.campusconnect.announcement.entity;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import com.campusconnect.reference.converter.ReferenceIdConverters;
import com.campusconnect.reference.enums.AnnouncementStatus;
import com.campusconnect.reference.enums.PriorityLevel;
import com.campusconnect.reference.enums.Role;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "announcements")
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "announcement_id", nullable = false, updatable = false)
    private Long announcementId;

    @Column(name = "author_user_id", nullable = false, updatable = false)
    private Long authorUserId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Convert(converter = ReferenceIdConverters.PriorityLevelConverter.class)
    @Column(name = "priority_level_id", nullable = false)
    private PriorityLevel priority;

    @Convert(converter = ReferenceIdConverters.AnnouncementStatusConverter.class)
    @Column(name = "announcement_status_id", nullable = false)
    private AnnouncementStatus status = AnnouncementStatus.DRAFT;

    @Column(name = "is_pinned", nullable = false)
    private boolean pinned;

    @Column(name = "publish_at")
    private LocalDateTime publishAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "announcement_target_roles",
            joinColumns = @JoinColumn(name = "announcement_id"))
    @Convert(converter = ReferenceIdConverters.RoleConverter.class)
    @Column(name = "role_id", nullable = false)
    private Set<Role> targetRoles = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "announcement_target_departments",
            joinColumns = @JoinColumn(name = "announcement_id"))
    @Column(name = "department_id", nullable = false)
    private Set<Integer> targetDepartmentIds = new HashSet<>();

    protected Announcement() {
    }

    public Announcement(
            Long authorUserId,
            String title,
            String body,
            PriorityLevel priority,
            boolean pinned,
            LocalDateTime publishAt,
            LocalDateTime expiresAt,
            Set<Role> targetRoles,
            Set<Integer> targetDepartmentIds) {
        this.authorUserId = Objects.requireNonNull(
                authorUserId, "authorUserId must not be null");
        updateDetails(
                title, body, priority, pinned, publishAt, expiresAt,
                targetRoles, targetDepartmentIds);
    }

    public void updateDetails(
            String title,
            String body,
            PriorityLevel priority,
            boolean pinned,
            LocalDateTime publishAt,
            LocalDateTime expiresAt,
            Set<Role> targetRoles,
            Set<Integer> targetDepartmentIds) {
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.body = Objects.requireNonNull(body, "body must not be null");
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.pinned = pinned;
        this.publishAt = publishAt;
        this.expiresAt = expiresAt;
        this.targetRoles.clear();
        this.targetRoles.addAll(targetRoles);
        this.targetDepartmentIds.clear();
        this.targetDepartmentIds.addAll(targetDepartmentIds);
    }

    public void publish(LocalDateTime publishedAt) {
        this.status = AnnouncementStatus.PUBLISHED;
        this.publishedAt = Objects.requireNonNull(publishedAt, "publishedAt must not be null");
        if (publishAt == null) {
            this.publishAt = publishedAt;
        }
    }

    public void archive() {
        this.status = AnnouncementStatus.ARCHIVED;
    }

    public Long getAnnouncementId() { return announcementId; }
    public Long getAuthorUserId() { return authorUserId; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public PriorityLevel getPriority() { return priority; }
    public AnnouncementStatus getStatus() { return status; }
    public boolean isPinned() { return pinned; }
    public LocalDateTime getPublishAt() { return publishAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Set<Role> getTargetRoles() { return Set.copyOf(targetRoles); }
    public Set<Integer> getTargetDepartmentIds() { return Set.copyOf(targetDepartmentIds); }
}
