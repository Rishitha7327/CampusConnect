package com.campusconnect.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import com.campusconnect.auth.port.notification.NotificationRecipient;
import com.campusconnect.auth.port.notification.NotificationRecipientPort;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.notification.dto.NotificationPageResponse;
import com.campusconnect.notification.dto.NotificationPreferencesResponse;
import com.campusconnect.notification.dto.NotificationResponse;
import com.campusconnect.notification.email.EmailDeliveryPort;
import com.campusconnect.notification.email.EmailDeliveryRequest;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.notification.repository.NotificationPreferencesRepository;
import com.campusconnect.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class NotificationServiceTest {

    private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
    private final NotificationPreferencesRepository preferencesRepository =
            mock(NotificationPreferencesRepository.class);
    private final NotificationRecipientPort recipientPort = mock(NotificationRecipientPort.class);
    private final EmailDeliveryPort emailDeliveryPort = mock(EmailDeliveryPort.class);
    private final NotificationService service = new NotificationService(
            notificationRepository,
            preferencesRepository,
            recipientPort,
            emailDeliveryPort,
            "https://campus.example.test/");

    @BeforeEach
    void setUp() {
        when(recipientPort.findRecipients(Set.of(42L))).thenReturn(Map.of(
                42L, new NotificationRecipient(42L, "Alex Student", "alex@example.test")));
        when(preferencesRepository.findForUsers(Set.of(42L))).thenReturn(Map.of(
                42L, NotificationPreferencesResponse.defaults()));
    }

    @Test
    void createsRecipientScopedInAppAndEmailEventsUsingServerOwnedRecipientData() {
        NotificationEvent event = meetingEvent("meeting-123-accepted", 42L);

        service.create(event);

        verify(notificationRepository).createAllIfAbsent(eq(List.of(event)), any());
        ArgumentCaptor<EmailDeliveryRequest> emailRequest =
                ArgumentCaptor.forClass(EmailDeliveryRequest.class);
        verify(emailDeliveryPort).enqueue(emailRequest.capture());
        assertThat(emailRequest.getValue().recipientEmail()).isEqualTo("alex@example.test");
        assertThat(emailRequest.getValue().recipientName()).isEqualTo("Alex Student");
        assertThat(emailRequest.getValue().actionUrl())
                .isEqualTo("https://campus.example.test/student/meetings/123");
    }

    @Test
    void repeatedEventsReuseTheSameStableDeduplicationHash() {
        NotificationEvent event = meetingEvent("meeting-123-accepted", 42L);

        service.create(event);
        service.create(event);

        verify(notificationRepository, times(2))
                .createAllIfAbsent(eq(List.of(event)), org.mockito.ArgumentMatchers.argThat(
                        hashes -> hashes.size() == 1
                                && hashes.getFirst().length() == 64
                                && !hashes.getFirst().contains("meeting-123")));
    }

    @Test
    void categoryAndGlobalEmailPreferencesSuppressNonEssentialEmail() {
        NotificationEvent event = meetingEvent("meeting-123-requested", 42L);
        when(preferencesRepository.findForUsers(Set.of(42L)))
                .thenReturn(Map.of(42L, new NotificationPreferencesResponse(
                        true, true, false, true, true, true, true)));

        service.create(event);

        verify(notificationRepository).createAllIfAbsent(eq(List.of(event)), any());
        verifyNoInteractions(emailDeliveryPort);
    }

    @Test
    void createsAnnouncementEventsUsingBatchedRecipientAndPreferenceLookups() {
        NotificationEvent studentEvent = new NotificationEvent(
                "announcement-21-student-42",
                42L,
                NotificationKind.ANNOUNCEMENT,
                "Exam schedule",
                "A new announcement has been published.",
                "ANNOUNCEMENT",
                21L,
                "/student/announcements",
                NotificationEmailTemplate.ANNOUNCEMENT,
                null,
                Map.of());
        NotificationEvent facultyEvent = new NotificationEvent(
                "announcement-21-faculty-43",
                43L,
                NotificationKind.ANNOUNCEMENT,
                "Exam schedule",
                "A new announcement has been published.",
                "ANNOUNCEMENT",
                21L,
                "/faculty/announcements",
                NotificationEmailTemplate.ANNOUNCEMENT,
                null,
                Map.of());
        when(recipientPort.findRecipients(Set.of(42L, 43L))).thenReturn(Map.of(
                42L, new NotificationRecipient(42L, "Student", "student@example.test"),
                43L, new NotificationRecipient(43L, "Faculty", "faculty@example.test")));
        when(preferencesRepository.findForUsers(Set.of(42L, 43L))).thenReturn(Map.of(
                42L, NotificationPreferencesResponse.defaults(),
                43L, NotificationPreferencesResponse.defaults()));

        service.createAll(List.of(studentEvent, facultyEvent));

        verify(recipientPort).findRecipients(Set.of(42L, 43L));
        verify(preferencesRepository).findForUsers(Set.of(42L, 43L));
        verify(notificationRepository).createAllIfAbsent(
                eq(List.of(studentEvent, facultyEvent)), any());
        ArgumentCaptor<List<EmailDeliveryRequest>> emailRequests =
                ArgumentCaptor.forClass((Class) List.class);
        verify(emailDeliveryPort).enqueueAll(emailRequests.capture());
        assertThat(emailRequests.getValue()).hasSize(2)
                .extracting(EmailDeliveryRequest::recipientEmail)
                .containsExactly("student@example.test", "faculty@example.test");
    }

    @Test
    void mandatoryVerificationEmailIgnoresOrdinaryEmailPreferences() {
        NotificationEvent event = new NotificationEvent(
                "verification-token-event",
                42L,
                NotificationKind.ACCOUNT,
                "Verify your account",
                "Confirm your email address.",
                null,
                null,
                "/verify-email",
                NotificationEmailTemplate.VERIFICATION,
                "Verify email",
                Map.of());
        when(preferencesRepository.findForUsers(Set.of(42L)))
                .thenReturn(Map.of(42L, new NotificationPreferencesResponse(
                        false, false, false, false, false, false, false)));

        service.create(event);

        verifyNoInteractions(notificationRepository);
        verify(emailDeliveryPort).enqueue(any(EmailDeliveryRequest.class));
    }

    @Test
    void listingUsesOnlyTheRequestedRecipientAndRejectsInvalidPagination() {
        NotificationResponse item = new NotificationResponse(
                4L,
                "Meeting accepted",
                "Your meeting is confirmed.",
                NotificationKind.MEETING,
                "MEETING",
                123L,
                false,
                java.time.Instant.parse("2026-03-10T12:00:00Z"),
                null,
                "/student/meetings/123");
        when(notificationRepository.findForRecipient(42L, 10, 20L)).thenReturn(List.of(item));
        when(notificationRepository.countForRecipient(42L)).thenReturn(21L);

        NotificationPageResponse page = service.list(42L, 2, 10);

        assertThat(page.notifications()).containsExactly(item);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.totalPages()).isEqualTo(3);
        verify(notificationRepository).findForRecipient(42L, 10, 20L);
        assertThatThrownBy(() -> service.list(42L, 0, 101))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void marksOwnedNotificationReadIdempotentlyButDoesNotRevealAnotherRecipientsRows() {
        when(notificationRepository.markRead(42L, 8L)).thenReturn(0);
        when(notificationRepository.existsForRecipient(42L, 8L)).thenReturn(true);
        service.markRead(42L, 8L);

        when(notificationRepository.markRead(42L, 99L)).thenReturn(0);
        when(notificationRepository.existsForRecipient(42L, 99L)).thenReturn(false);
        assertThatThrownBy(() -> service.markRead(42L, 99L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("not found");
        verify(notificationRepository).markRead(42L, 8L);
        verify(notificationRepository).existsForRecipient(42L, 99L);
    }

    @Test
    void preferenceUpdatesPersistForJwtOwnerAndMissingPreferenceRowsUseDefaults() {
        NotificationPreferencesResponse defaults = NotificationPreferencesResponse.defaults();
        assertThat(defaults.inAppEnabled()).isTrue();
        assertThat(defaults.emailEnabled()).isTrue();

        NotificationPreferencesResponse updated =
                new NotificationPreferencesResponse(true, false, true, false, true, true, true);
        when(recipientPort.exists(42L)).thenReturn(true);

        assertThat(service.updatePreferences(42L, updated)).isEqualTo(updated);

        verify(preferencesRepository).save(42L, updated);
    }

    private static NotificationEvent meetingEvent(String key, long recipientId) {
        return new NotificationEvent(
                key,
                recipientId,
                NotificationKind.MEETING,
                "Meeting update",
                "Your meeting request has been accepted.",
                "MEETING",
                123L,
                "/student/meetings/123",
                NotificationEmailTemplate.MEETING_STATUS_UPDATE,
                "View meeting",
                Map.of("Status", "Accepted"));
    }
}
