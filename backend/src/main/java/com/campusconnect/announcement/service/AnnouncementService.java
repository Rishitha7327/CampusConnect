package com.campusconnect.announcement.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.campusconnect.academic.port.announcement.AnnouncementAcademicDataPort;
import com.campusconnect.announcement.dto.AnnouncementPageResponse;
import com.campusconnect.announcement.dto.AnnouncementResponse;
import com.campusconnect.announcement.dto.AnnouncementUpsertRequest;
import com.campusconnect.announcement.entity.Announcement;
import com.campusconnect.announcement.repository.AnnouncementNotificationDispatchRepository;
import com.campusconnect.announcement.repository.AnnouncementNotificationRecipient;
import com.campusconnect.announcement.repository.AnnouncementRepository;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.profile.port.announcement.StudentDepartmentLookupPort;
import com.campusconnect.reference.enums.AnnouncementStatus;
import com.campusconnect.reference.enums.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final AnnouncementAcademicDataPort academicDataPort;
    private final StudentDepartmentLookupPort studentDepartmentLookupPort;
    private final AuditPort auditPort;
    private final NotificationEventPort notificationEventPort;
    private final AnnouncementNotificationDispatchRepository dispatchRepository;
    private final int dispatchBatchSize;
    private final Clock clock;

    @Autowired
    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            AnnouncementAcademicDataPort academicDataPort,
            StudentDepartmentLookupPort studentDepartmentLookupPort,
            AuditPort auditPort,
            NotificationEventPort notificationEventPort,
            AnnouncementNotificationDispatchRepository dispatchRepository,
            @Value("${campusconnect.announcements.notification-dispatch-batch-size:20}")
                    int dispatchBatchSize) {
        this(
                announcementRepository,
                academicDataPort,
                studentDepartmentLookupPort,
                auditPort,
                notificationEventPort,
                dispatchRepository,
                dispatchBatchSize,
                Clock.systemUTC());
    }

    AnnouncementService(
            AnnouncementRepository announcementRepository,
            AnnouncementAcademicDataPort academicDataPort,
            StudentDepartmentLookupPort studentDepartmentLookupPort,
            AuditPort auditPort,
            NotificationEventPort notificationEventPort,
            AnnouncementNotificationDispatchRepository dispatchRepository,
            int dispatchBatchSize,
            Clock clock) {
        this.announcementRepository = Objects.requireNonNull(
                announcementRepository, "announcementRepository must not be null");
        this.academicDataPort = Objects.requireNonNull(
                academicDataPort, "academicDataPort must not be null");
        this.studentDepartmentLookupPort = Objects.requireNonNull(
                studentDepartmentLookupPort, "studentDepartmentLookupPort must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
        this.dispatchRepository = Objects.requireNonNull(
                dispatchRepository, "dispatchRepository must not be null");
        if (dispatchBatchSize < 1 || dispatchBatchSize > 100) {
            throw new IllegalArgumentException(
                    "Announcement notification dispatch batch size must be between 1 and 100.");
        }
        this.dispatchBatchSize = dispatchBatchSize;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional(readOnly = true)
    public AnnouncementPageResponse listForAdmin(
            int page, int size, AnnouncementStatus status, String search) {
        Page<AnnouncementResponse> announcements =
                announcementRepository.searchForAdmin(
                                status,
                                normalizeOptional(search),
                                PageRequest.of(page, size))
                        .map(AnnouncementResponse::from);
        return pageResponse(announcements);
    }

    @Transactional(readOnly = true)
    public AnnouncementPageResponse listVisible(
            Long userId, Role role, int page, int size) {
        if (role != Role.STUDENT && role != Role.FACULTY) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ANNOUNCEMENT_FEED_FORBIDDEN",
                    "Announcements are available to student and faculty accounts.");
        }
        Integer departmentId = role == Role.STUDENT
                ? studentDepartmentLookupPort.findStudentDepartmentId(userId).orElse(null)
                : academicDataPort.findFacultyDepartmentId(userId).orElse(null);
        Page<AnnouncementResponse> announcements =
                announcementRepository.findVisibleToRoleAndDepartment(
                                LocalDateTime.now(clock),
                                role.getId(),
                                departmentId == null ? 0 : departmentId,
                                PageRequest.of(page, size))
                        .map(AnnouncementResponse::from);
        return pageResponse(announcements);
    }

    @Transactional
    public AnnouncementResponse create(
            AnnouncementUpsertRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        validateRequest(request);
        Set<Role> targetRoles = normalizeTargetRoles(request.targetRoles());
        Set<Integer> targetDepartmentIds =
                normalizeDepartmentIds(request.targetDepartmentIds());
        validateTargets(targetRoles, targetDepartmentIds);
        validateSchedule(request.publishAt(), request.expiresAt());

        Announcement announcement = new Announcement(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                request.title().trim(),
                request.body().trim(),
                request.priority(),
                request.pinned(),
                request.publishAt(),
                request.expiresAt(),
                targetRoles,
                targetDepartmentIds);
        Announcement saved = save(announcement);
        recordAudit(
                actorId,
                actorEmail,
                actorRole,
                "ANNOUNCEMENT_CREATED",
                saved,
                null);
        return AnnouncementResponse.from(saved);
    }

    @Transactional
    public AnnouncementResponse update(
            Long announcementId,
            AnnouncementUpsertRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        validateRequest(request);
        Set<Role> targetRoles = normalizeTargetRoles(request.targetRoles());
        Set<Integer> targetDepartmentIds =
                normalizeDepartmentIds(request.targetDepartmentIds());
        validateTargets(targetRoles, targetDepartmentIds);
        validateSchedule(request.publishAt(), request.expiresAt());

        Announcement announcement = findForUpdate(announcementId);
        Map<String, Object> oldValues = auditValues(announcement);
        boolean targetingChanged = !announcement.getTargetRoles().equals(targetRoles)
                || !announcement.getTargetDepartmentIds().equals(targetDepartmentIds);
        boolean alreadyPublished = announcement.getStatus() == AnnouncementStatus.PUBLISHED;
        announcement.updateDetails(
                request.title().trim(),
                request.body().trim(),
                request.priority(),
                request.pinned(),
                request.publishAt(),
                request.expiresAt(),
                targetRoles,
                targetDepartmentIds);
        Announcement saved = save(announcement);
        recordAudit(
                actorId,
                actorEmail,
                actorRole,
                "ANNOUNCEMENT_UPDATED",
                saved,
                oldValues);
        if (alreadyPublished && targetingChanged) {
            notifyEligibleRecipients(saved);
            if (isDue(saved, LocalDateTime.now(clock))) {
                dispatchRepository.markPendingProcessed(saved.getAnnouncementId());
            }
        }
        if (alreadyPublished) {
            dispatchRepository.reschedulePending(
                    saved.getAnnouncementId(), dispatchTime(saved, LocalDateTime.now(clock)));
        }
        return AnnouncementResponse.from(saved);
    }

    @Transactional
    public AnnouncementResponse publish(
            Long announcementId,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Announcement announcement = findForUpdate(announcementId);
        if (announcement.getStatus() == AnnouncementStatus.PUBLISHED) {
            return AnnouncementResponse.from(announcement);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        validateSchedule(announcement.getPublishAt(), announcement.getExpiresAt());
        if (announcement.getExpiresAt() != null
                && !announcement.getExpiresAt().isAfter(now)) {
            throw invalidSchedule("An expired announcement cannot be published.");
        }
        Map<String, Object> oldValues = auditValues(announcement);
        announcement.publish(now);
        Announcement saved = save(announcement);
        recordAudit(
                actorId,
                actorEmail,
                actorRole,
                "ANNOUNCEMENT_PUBLISHED",
                saved,
                oldValues);
        if (isDue(saved, now)) {
            notifyEligibleRecipients(saved);
            dispatchRepository.markProcessedOrInsert(saved.getAnnouncementId(), now);
        } else {
            dispatchRepository.schedulePending(
                    saved.getAnnouncementId(), saved.getPublishAt());
        }
        return AnnouncementResponse.from(saved);
    }

    @Transactional
    public AnnouncementResponse archive(
            Long announcementId,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Announcement announcement = findForUpdate(announcementId);
        if (announcement.getStatus() == AnnouncementStatus.ARCHIVED) {
            return AnnouncementResponse.from(announcement);
        }
        Map<String, Object> oldValues = auditValues(announcement);
        announcement.archive();
        Announcement saved = save(announcement);
        dispatchRepository.cancelPending(saved.getAnnouncementId());
        recordAudit(
                actorId,
                actorEmail,
                actorRole,
                "ANNOUNCEMENT_ARCHIVED",
                saved,
                oldValues);
        return AnnouncementResponse.from(saved);
    }

    @Scheduled(
            fixedDelayString =
                    "${campusconnect.announcements.notification-dispatch-interval-ms:15000}")
    @Transactional
    public void dispatchDueAnnouncementNotifications() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Long> announcementIds =
                dispatchRepository.findDueAnnouncementIds(now, dispatchBatchSize);
        for (Long announcementId : announcementIds) {
            Announcement announcement = findForUpdate(announcementId);
            if (!dispatchRepository.claim(announcementId, now)) {
                continue;
            }
            if (announcement.getStatus() == AnnouncementStatus.PUBLISHED) {
                notifyEligibleRecipients(announcement);
            }
            dispatchRepository.markProcessed(announcementId);
        }
    }

    private AnnouncementPageResponse pageResponse(Page<AnnouncementResponse> page) {
        return new AnnouncementPageResponse(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    private void validateRequest(AnnouncementUpsertRequest request) {
        if (request == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ANNOUNCEMENT",
                    "Announcement details are required.");
        }
    }

    private void validateSchedule(LocalDateTime publishAt, LocalDateTime expiresAt) {
        if (publishAt != null && expiresAt != null && !expiresAt.isAfter(publishAt)) {
            throw invalidSchedule("The expiry date must be later than the publication date.");
        }
    }

    private void validateTargets(Set<Role> targetRoles, Set<Integer> targetDepartmentIds) {
        if (targetRoles.contains(Role.ADMIN)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ANNOUNCEMENT_TARGET",
                    "Announcements may target students and faculty, not administrator accounts.");
        }
        if (!targetDepartmentIds.isEmpty()) {
            if (!academicDataPort.departmentsExist(targetDepartmentIds)) {
                throw new ResourceNotFoundException(
                        "DEPARTMENT_NOT_FOUND",
                        "One or more selected departments were not found.");
            }
        }
    }

    private Set<Role> normalizeTargetRoles(Set<Role> targetRoles) {
        return targetRoles == null ? Set.of() : Set.copyOf(targetRoles);
    }

    private Set<Integer> normalizeDepartmentIds(Set<Integer> departmentIds) {
        return departmentIds == null ? Set.of() : Set.copyOf(departmentIds);
    }

    private Announcement findForUpdate(Long announcementId) {
        return announcementRepository.findByIdForUpdate(announcementId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ANNOUNCEMENT_NOT_FOUND", "The announcement was not found."));
    }

    private Announcement save(Announcement announcement) {
        try {
            return announcementRepository.saveAndFlush(announcement);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "ANNOUNCEMENT_CONFLICT",
                    "The announcement or one of its targets conflicts with existing data.");
        }
    }

    private Map<String, Object> auditValues(Announcement announcement) {
        return Map.of(
                "title", announcement.getTitle(),
                "priority", announcement.getPriority().name(),
                "status", announcement.getStatus().name(),
                "targetRoleCount", announcement.getTargetRoles().size(),
                "targetDepartmentCount", announcement.getTargetDepartmentIds().size());
    }

    private void notifyEligibleRecipients(Announcement announcement) {
        long afterUserId = 0;
        List<AnnouncementNotificationRecipient> recipients;
        do {
            recipients = announcementRepository.findNotificationRecipientIds(
                    announcement.getAnnouncementId(),
                    LocalDateTime.now(clock),
                    afterUserId,
                    200);
            if (recipients.isEmpty()) {
                return;
            }
            String preview = announcement.getBody().substring(
                    0, Math.min(announcement.getBody().length(), 1000));
            List<NotificationEvent> events = recipients.stream()
                    .map(recipient -> new NotificationEvent(
                            "announcement:" + announcement.getAnnouncementId()
                                    + ":published:" + recipient.getUserId(),
                            recipient.getUserId(),
                            NotificationKind.ANNOUNCEMENT,
                            announcement.getTitle(),
                            "A new announcement has been published for your campus community.",
                            "ANNOUNCEMENT",
                            announcement.getAnnouncementId(),
                            "/" + recipient.getRoleCode().toLowerCase(java.util.Locale.ROOT)
                                    + "/announcements",
                            NotificationEmailTemplate.ANNOUNCEMENT,
                            null,
                            Map.of("Announcement", preview)))
                    .toList();
            notificationEventPort.createAll(events);
            afterUserId = recipients.getLast().getUserId();
        } while (recipients.size() == 200);
    }

    private boolean isDue(Announcement announcement, LocalDateTime now) {
        return announcement.getPublishAt() == null || !announcement.getPublishAt().isAfter(now);
    }

    private LocalDateTime dispatchTime(Announcement announcement, LocalDateTime now) {
        return isDue(announcement, now) ? now : announcement.getPublishAt();
    }

    private void recordAudit(
            Long actorId,
            String actorEmail,
            String actorRole,
            String action,
            Announcement announcement,
            Map<String, Object> oldValues) {
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                action,
                "ANNOUNCEMENT",
                announcement.getAnnouncementId().toString(),
                oldValues,
                auditValues(announcement),
                null,
                null));
    }

    private ApiException invalidSchedule(String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST, "INVALID_ANNOUNCEMENT_SCHEDULE", message);
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
