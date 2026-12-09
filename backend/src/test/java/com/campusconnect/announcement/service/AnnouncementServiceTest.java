package com.campusconnect.announcement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.campusconnect.academic.port.announcement.AnnouncementAcademicDataPort;
import com.campusconnect.announcement.dto.AnnouncementUpsertRequest;
import com.campusconnect.announcement.entity.Announcement;
import com.campusconnect.announcement.repository.AnnouncementNotificationDispatchRepository;
import com.campusconnect.announcement.repository.AnnouncementNotificationRecipient;
import com.campusconnect.announcement.repository.AnnouncementRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.profile.port.announcement.StudentDepartmentLookupPort;
import com.campusconnect.reference.enums.PriorityLevel;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

class AnnouncementServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);

    private final AnnouncementRepository announcementRepository =
            mock(AnnouncementRepository.class);
    private final AnnouncementAcademicDataPort academicDataPort =
            mock(AnnouncementAcademicDataPort.class);
    private final StudentDepartmentLookupPort studentDepartmentLookupPort =
            mock(StudentDepartmentLookupPort.class);
    private final AuditPort auditPort = mock(AuditPort.class);
    private final NotificationEventPort notificationEventPort = mock(NotificationEventPort.class);
    private final AnnouncementNotificationDispatchRepository dispatchRepository =
            mock(AnnouncementNotificationDispatchRepository.class);
    private final AnnouncementService service = new AnnouncementService(
            announcementRepository,
            academicDataPort,
            studentDepartmentLookupPort,
            auditPort,
            notificationEventPort,
            dispatchRepository,
            20,
            Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void limitsFeedToAuthenticatedStudentRoleAndDepartment() {
        when(studentDepartmentLookupPort.findStudentDepartmentId(42L))
                .thenReturn(java.util.Optional.of(7));
        when(announcementRepository.findVisibleToRoleAndDepartment(
                NOW, Role.STUDENT.getId(), 7, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        var result = service.listVisible(42L, Role.STUDENT, 0, 20);

        assertThat(result.announcements()).isEmpty();
        verify(announcementRepository).findVisibleToRoleAndDepartment(
                NOW, Role.STUDENT.getId(), 7, PageRequest.of(0, 20));
        verify(academicDataPort, never()).findFacultyDepartmentId(42L);
    }

    @Test
    void unprofiledFacultyGetsAFeedQueryWithNoDepartmentMatch() {
        when(academicDataPort.findFacultyDepartmentId(42L))
                .thenReturn(java.util.Optional.empty());
        when(announcementRepository.findVisibleToRoleAndDepartment(
                NOW, Role.FACULTY.getId(), 0, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        service.listVisible(42L, Role.FACULTY, 0, 20);

        verify(announcementRepository).findVisibleToRoleAndDepartment(
                NOW, Role.FACULTY.getId(), 0, PageRequest.of(0, 20));
    }

    @Test
    void rejectsAdminAudienceWithoutPersisting() {
        AnnouncementUpsertRequest request = request(
                Set.of(Role.ADMIN), Set.of(), null, null);

        assertThatThrownBy(() -> service.create(
                request, 9L, "admin@example.test", "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("INVALID_ANNOUNCEMENT_TARGET");

        verify(announcementRepository, never()).saveAndFlush(any(Announcement.class));
        verify(auditPort, never()).record(any());
    }

    @Test
    void rejectsExpiryBeforePublicationTime() {
        AnnouncementUpsertRequest request = request(
                Set.of(), Set.of(), NOW.plusDays(2), NOW.plusDays(1));

        assertThatThrownBy(() -> service.create(
                request, 9L, "admin@example.test", "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("INVALID_ANNOUNCEMENT_SCHEDULE");

        verify(announcementRepository, never()).saveAndFlush(any(Announcement.class));
    }

    @Test
    void rejectsPublishingAnExpiredAnnouncement() {
        Announcement expired = new Announcement(
                9L,
                "Past notice",
                "This notice is expired.",
                PriorityLevel.NORMAL,
                false,
                NOW.minusDays(2),
                NOW.minusDays(1),
                Set.of(),
                Set.of());
        when(announcementRepository.findByIdForUpdate(11L)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.publish(
                11L, 9L, "admin@example.test", "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("INVALID_ANNOUNCEMENT_SCHEDULE");

        verify(announcementRepository, never()).saveAndFlush(expired);
    }

    @Test
    void doesNotRepublishAnAlreadyPublishedAnnouncement() {
        Announcement published = new Announcement(
                9L,
                "Current notice",
                "This announcement is already published.",
                PriorityLevel.NORMAL,
                false,
                NOW.minusHours(1),
                null,
                Set.of(),
                Set.of());
        published.publish(NOW.minusHours(1));
        when(announcementRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(published));

        var result = service.publish(12L, 9L, "admin@example.test", "ADMIN");

        assertThat(result.status()).isEqualTo("PUBLISHED");
        verify(announcementRepository, never()).saveAndFlush(published);
        verify(auditPort, never()).record(any());
    }

    @Test
    void publishesNotificationsOnlyToPagedEligibleRecipients() {
        Announcement draft = new Announcement(
                9L,
                "Exam schedule",
                "The examination timetable is available.",
                PriorityLevel.NORMAL,
                false,
                NOW.minusHours(1),
                null,
                Set.of(Role.STUDENT),
                Set.of(7));
        ReflectionTestUtils.setField(draft, "announcementId", 21L);
        AnnouncementNotificationRecipient recipient =
                mock(AnnouncementNotificationRecipient.class);
        when(recipient.getUserId()).thenReturn(42L);
        when(recipient.getRoleCode()).thenReturn("STUDENT");
        when(announcementRepository.findByIdForUpdate(21L)).thenReturn(Optional.of(draft));
        when(announcementRepository.saveAndFlush(draft)).thenReturn(draft);
        when(announcementRepository.findNotificationRecipientIds(21L, NOW, 0L, 200))
                .thenReturn(List.of(recipient));
        when(announcementRepository.findNotificationRecipientIds(21L, NOW, 42L, 200))
                .thenReturn(List.of());

        service.publish(21L, 9L, "admin@example.test", "ADMIN");

        ArgumentCaptor<List<NotificationEvent>> events =
                ArgumentCaptor.forClass((Class) List.class);
        verify(notificationEventPort).createAll(events.capture());
        assertThat(events.getValue()).singleElement().satisfies(event -> {
            assertThat(event.recipientUserId()).isEqualTo(42L);
            assertThat(event.entityId()).isEqualTo(21L);
            assertThat(event.actionUrl()).isEqualTo("/student/announcements");
            assertThat(event.idempotencyKey()).isEqualTo("announcement:21:published:42");
        });
        verify(announcementRepository).findNotificationRecipientIds(21L, NOW, 0L, 200);
    }

    @Test
    void schedulesFutureAnnouncementDispatchWithoutNotifyingBeforePublishTime() {
        LocalDateTime publishAt = NOW.plusHours(1);
        Announcement scheduled = new Announcement(
                9L,
                "Scheduled notice",
                "This announcement is not public yet.",
                PriorityLevel.NORMAL,
                false,
                publishAt,
                null,
                Set.of(Role.STUDENT),
                Set.of(7));
        ReflectionTestUtils.setField(scheduled, "announcementId", 23L);
        when(announcementRepository.findByIdForUpdate(23L))
                .thenReturn(Optional.of(scheduled));
        when(announcementRepository.saveAndFlush(scheduled)).thenReturn(scheduled);

        service.publish(23L, 9L, "admin@example.test", "ADMIN");

        verify(dispatchRepository).schedulePending(23L, publishAt);
        verify(notificationEventPort, never()).createAll(any());
        verify(announcementRepository, never())
                .findNotificationRecipientIds(anyLong(), any(), anyLong(), anyInt());
    }

    @Test
    void editsAndArchivesUpdateThePendingAnnouncementDispatch() {
        LocalDateTime originalPublishAt = NOW.plusHours(1);
        Announcement scheduled = new Announcement(
                9L,
                "Scheduled notice",
                "This announcement is not public yet.",
                PriorityLevel.NORMAL,
                false,
                originalPublishAt,
                null,
                Set.of(Role.STUDENT),
                Set.of(7));
        scheduled.publish(NOW);
        ReflectionTestUtils.setField(scheduled, "announcementId", 25L);
        when(academicDataPort.departmentsExist(Set.of(7))).thenReturn(true);
        when(announcementRepository.findByIdForUpdate(25L))
                .thenReturn(Optional.of(scheduled));
        when(announcementRepository.saveAndFlush(scheduled)).thenReturn(scheduled);

        service.update(
                25L,
                request(Set.of(Role.STUDENT), Set.of(7), NOW.plusHours(2), null),
                9L,
                "admin@example.test",
                "ADMIN");

        verify(dispatchRepository).reschedulePending(25L, NOW.plusHours(2));
        verify(notificationEventPort, never()).createAll(any());

        service.archive(25L, 9L, "admin@example.test", "ADMIN");

        verify(dispatchRepository).cancelPending(25L);
    }

    @Test
    void dispatchesDueScheduledAnnouncementsAndMarksThemProcessed() {
        Announcement scheduled = new Announcement(
                9L,
                "Scheduled notice",
                "This announcement is now public.",
                PriorityLevel.NORMAL,
                false,
                NOW.minusMinutes(1),
                null,
                Set.of(Role.STUDENT),
                Set.of(7));
        scheduled.publish(NOW.minusHours(1));
        ReflectionTestUtils.setField(scheduled, "announcementId", 24L);
        when(dispatchRepository.findDueAnnouncementIds(NOW, 20)).thenReturn(List.of(24L));
        when(announcementRepository.findByIdForUpdate(24L))
                .thenReturn(Optional.of(scheduled));
        when(dispatchRepository.claim(24L, NOW)).thenReturn(true);
        when(announcementRepository.findNotificationRecipientIds(24L, NOW, 0L, 200))
                .thenReturn(List.of());

        service.dispatchDueAnnouncementNotifications();

        verify(dispatchRepository).markProcessed(24L);
        verify(announcementRepository).findNotificationRecipientIds(24L, NOW, 0L, 200);
        verify(notificationEventPort, never()).createAll(any());
    }

    @Test
    void editingPublishedContentWithoutChangingTargetsDoesNotNotifyAgain() {
        Announcement published = new Announcement(
                9L,
                "Current notice",
                "Original announcement text.",
                PriorityLevel.NORMAL,
                false,
                NOW.minusHours(1),
                null,
                Set.of(Role.STUDENT),
                Set.of(7));
        published.publish(NOW.minusHours(1));
        ReflectionTestUtils.setField(published, "announcementId", 22L);
        when(academicDataPort.departmentsExist(Set.of(7))).thenReturn(true);
        when(announcementRepository.findByIdForUpdate(22L)).thenReturn(Optional.of(published));
        when(announcementRepository.saveAndFlush(published)).thenReturn(published);

        service.update(
                22L,
                request(Set.of(Role.STUDENT), Set.of(7), null, null),
                9L,
                "admin@example.test",
                "ADMIN");

        verify(notificationEventPort, never()).createAll(any());
        verify(announcementRepository, never())
                .findNotificationRecipientIds(anyLong(), any(), anyLong(), anyInt());
    }

    @Test
    void doesNotRearchiveAnAlreadyArchivedAnnouncement() {
        Announcement archived = new Announcement(
                9L,
                "Archived notice",
                "This announcement is archived.",
                PriorityLevel.NORMAL,
                false,
                null,
                null,
                Set.of(),
                Set.of());
        archived.archive();
        when(announcementRepository.findByIdForUpdate(13L)).thenReturn(Optional.of(archived));

        var result = service.archive(13L, 9L, "admin@example.test", "ADMIN");

        assertThat(result.status()).isEqualTo("ARCHIVED");
        verify(announcementRepository, never()).saveAndFlush(archived);
        verify(auditPort, never()).record(any());
    }

    private AnnouncementUpsertRequest request(
            Set<Role> roles,
            Set<Integer> departmentIds,
            LocalDateTime publishAt,
            LocalDateTime expiresAt) {
        return new AnnouncementUpsertRequest(
                "Campus notice",
                "A real announcement body.",
                PriorityLevel.NORMAL,
                false,
                publishAt,
                expiresAt,
                roles,
                departmentIds);
    }
}
