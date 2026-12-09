package com.campusconnect.notification.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

class EmailOutboxServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");
    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void encryptsAndDeduplicatesUsingARecipientScopedEventHash() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailPayloadCipher cipher = new EmailPayloadCipher(new ObjectMapper(), KEY);
        EmailOutboxService service = service(repository, cipher, 5);
        EmailDeliveryRequest request = request(
                "meeting:42:reminder:student", "student@example.test");

        service.enqueue(request);
        service.enqueue(request);

        ArgumentCaptor<String> eventHash = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> recipientReference = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<EncryptedEmailPayload> encrypted =
                ArgumentCaptor.forClass(EncryptedEmailPayload.class);
        verify(repository, org.mockito.Mockito.times(2)).enqueue(
                eventHash.capture(),
                recipientReference.capture(),
                eq(EmailTemplateType.MEETING_REMINDER),
                encrypted.capture(),
                eq(NOW));
        assertThat(eventHash.getAllValues()).hasSize(2).doesNotContain(request.idempotencyKey());
        assertThat(eventHash.getAllValues().get(0)).isEqualTo(eventHash.getAllValues().get(1));
        assertThat(recipientReference.getAllValues().get(0))
                .doesNotContain("student@example.test");
        assertThat(recipientReference.getAllValues().get(0))
                .isEqualTo(recipientReference.getAllValues().get(1));
        service.enqueue(request("meeting:42:reminder:student", "faculty@example.test"));
        ArgumentCaptor<String> thirdEventHash = ArgumentCaptor.forClass(String.class);
        verify(repository, org.mockito.Mockito.times(3)).enqueue(
                thirdEventHash.capture(),
                org.mockito.ArgumentMatchers.anyString(),
                eq(EmailTemplateType.MEETING_REMINDER),
                any(EncryptedEmailPayload.class),
                eq(NOW));
        assertThat(thirdEventHash.getAllValues().get(2))
                .isNotEqualTo(eventHash.getAllValues().get(0));
        assertThat(cipher.decrypt(encrypted.getAllValues().get(0)).recipientEmail())
                .isEqualTo("student@example.test");
    }

    @Test
    void schedulesRetryWithBoundedExponentialBackoffAndStopsAtMaximumAttempts() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailOutboxService service = service(repository, new EmailPayloadCipher(new ObjectMapper(), KEY), 2);
        EmailOutboxRecord firstAttempt = record(7L, 1);
        EmailOutboxRecord lastAttempt = record(7L, 2);
        when(repository.markRetry(eq(7L), eq("worker"), any(Instant.class), eq("SMTP_DELIVERY_FAILED")))
                .thenReturn(true);
        when(repository.markFailed(7L, "worker", "SMTP_DELIVERY_FAILED")).thenReturn(true);

        assertThat(service.recordFailure(
                firstAttempt, "worker", true, "SMTP_DELIVERY_FAILED")).isTrue();
        assertThat(service.recordFailure(
                lastAttempt, "worker", true, "SMTP_DELIVERY_FAILED")).isFalse();

        verify(repository).markRetry(
                7L, "worker", NOW.plusSeconds(30), "SMTP_DELIVERY_FAILED");
        verify(repository).markFailed(7L, "worker", "SMTP_DELIVERY_FAILED");
    }

    @Test
    void rejectsInvalidRecipientAndActionUrlBeforePersisting() {
        EmailOutboxRepository repository = mock(EmailOutboxRepository.class);
        EmailOutboxService service = service(repository, new EmailPayloadCipher(new ObjectMapper(), KEY), 5);

        assertThatThrownBy(() -> service.enqueue(request("event-1", "invalid-address")))
                .isInstanceOf(IllegalArgumentException.class);
        EmailDeliveryRequest unsafeUrl = new EmailDeliveryRequest(
                "event-2", "student@example.test", "Student", EmailTemplateType.ANNOUNCEMENT,
                "Title", "Message", "Open", "javascript:alert(1)", Map.of());
        assertThatThrownBy(() -> service.enqueue(unsafeUrl))
                .isInstanceOf(IllegalArgumentException.class);
        org.mockito.Mockito.verifyNoInteractions(repository);
    }

    private static EmailOutboxService service(
            EmailOutboxRepository repository, EmailPayloadCipher cipher, int maxAttempts) {
        return new EmailOutboxService(
                repository,
                cipher,
                10,
                60,
                maxAttempts,
                30,
                60,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static EmailDeliveryRequest request(String idempotencyKey, String recipient) {
        return new EmailDeliveryRequest(
                idempotencyKey,
                recipient,
                "Test Student",
                EmailTemplateType.MEETING_REMINDER,
                "Meeting reminder",
                "You have a meeting soon.",
                "Open meeting",
                "https://campus.test/meetings/42",
                Map.of("When", "Tomorrow"));
    }

    private static EmailOutboxRecord record(long id, int attemptCount) {
        return new EmailOutboxRecord(
                id,
                "recipient-hash",
                EmailTemplateType.MEETING_REMINDER,
                new EncryptedEmailPayload(new byte[12], new byte[16]),
                attemptCount);
    }
}
