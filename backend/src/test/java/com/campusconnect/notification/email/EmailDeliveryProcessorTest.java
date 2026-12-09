package com.campusconnect.notification.email;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import tools.jackson.databind.ObjectMapper;

class EmailDeliveryProcessorTest {

    private static final String KEY = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void marksProviderAcceptedMessageSent() {
        EmailOutboxService outbox = mock(EmailOutboxService.class);
        SmtpEmailSender sender = mock(SmtpEmailSender.class);
        EmailPayloadCipher cipher = new EmailPayloadCipher(new ObjectMapper(), KEY);
        EmailPayload payload = payload();
        EmailOutboxRecord record = record(cipher.encrypt(payload), 1);
        when(outbox.claimDue(anyString())).thenReturn(List.of(record));
        EmailDeliveryProcessor processor = new EmailDeliveryProcessor(outbox, cipher, sender);

        processor.processDueEmails();

        verify(sender).send(EmailTemplateType.ANNOUNCEMENT, payload);
        verify(outbox).markSent(eq(record), anyString());
    }

    @Test
    void schedulesRetryAfterTemporarySmtpFailure() {
        EmailOutboxService outbox = mock(EmailOutboxService.class);
        SmtpEmailSender sender = mock(SmtpEmailSender.class);
        EmailPayloadCipher cipher = new EmailPayloadCipher(new ObjectMapper(), KEY);
        EmailOutboxRecord record = record(cipher.encrypt(payload()), 1);
        when(outbox.claimDue(anyString())).thenReturn(List.of(record));
        doThrow(new MailSendException("test-only provider failure"))
                .when(sender).send(eq(EmailTemplateType.ANNOUNCEMENT), any(EmailPayload.class));
        EmailDeliveryProcessor processor = new EmailDeliveryProcessor(outbox, cipher, sender);

        processor.processDueEmails();

        verify(outbox).recordFailure(
                eq(record), anyString(), eq(true), eq("SMTP_DELIVERY_FAILED"));
    }

    @Test
    void marksSmtpAuthenticationFailurePermanent() {
        EmailOutboxService outbox = mock(EmailOutboxService.class);
        SmtpEmailSender sender = mock(SmtpEmailSender.class);
        EmailPayloadCipher cipher = new EmailPayloadCipher(new ObjectMapper(), KEY);
        EmailOutboxRecord record = record(cipher.encrypt(payload()), 1);
        when(outbox.claimDue(anyString())).thenReturn(List.of(record));
        doThrow(new MailAuthenticationException("test-only authentication failure"))
                .when(sender).send(eq(EmailTemplateType.ANNOUNCEMENT), any(EmailPayload.class));
        EmailDeliveryProcessor processor = new EmailDeliveryProcessor(outbox, cipher, sender);

        processor.processDueEmails();

        verify(outbox).recordFailure(
                eq(record), anyString(), eq(false), eq("SMTP_PERMANENT_FAILURE"));
    }

    private static EmailPayload payload() {
        return new EmailPayload(
                "student@example.test",
                "Student",
                "Campus announcement",
                "A new announcement is available.",
                "Open announcement",
                "https://campus.test/announcements/3",
                Map.of());
    }

    private static EmailOutboxRecord record(EncryptedEmailPayload payload, int attempts) {
        return new EmailOutboxRecord(
                17L,
                "recipient-hash",
                EmailTemplateType.ANNOUNCEMENT,
                payload,
                attempts);
    }
}
