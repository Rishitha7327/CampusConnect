package com.campusconnect.notification.email;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("!local-no-mail")
public class EmailDeliveryProcessor {

    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryProcessor.class);

    private final String workerId = UUID.randomUUID().toString();
    private final EmailOutboxService outboxService;
    private final EmailPayloadCipher payloadCipher;
    private final SmtpEmailSender smtpEmailSender;

    public EmailDeliveryProcessor(
            EmailOutboxService outboxService,
            EmailPayloadCipher payloadCipher,
            SmtpEmailSender smtpEmailSender) {
        this.outboxService = outboxService;
        this.payloadCipher = payloadCipher;
        this.smtpEmailSender = smtpEmailSender;
    }

    @Scheduled(fixedDelayString = "${campusconnect.email.outbox.poll-interval-ms:5000}")
    public void processDueEmails() {
        for (EmailOutboxRecord record : outboxService.claimDue(workerId)) {
            deliver(record);
        }
    }

    private void deliver(EmailOutboxRecord record) {
        try {
            EmailPayload payload = payloadCipher.decrypt(record.payload());
            smtpEmailSender.send(record.templateType(), payload);
        } catch (MailAuthenticationException | MailParseException exception) {
            recordFailure(record, false, "SMTP_PERMANENT_FAILURE");
            return;
        } catch (MailException exception) {
            recordFailure(record, true, "SMTP_DELIVERY_FAILED");
            return;
        } catch (EmailPayloadException exception) {
            recordFailure(record, false, "PAYLOAD_PROCESSING_FAILED");
            return;
        } catch (RuntimeException exception) {
            recordFailure(record, false, "TEMPLATE_OR_MESSAGE_PROCESSING_FAILED");
            return;
        }

        outboxService.markSent(record, workerId);
        log.info(
                "Email accepted by configured SMTP provider; eventId={}, templateType={}, attempt={}",
                record.eventId(),
                record.templateType(),
                record.attemptCount());
    }

    private void recordFailure(EmailOutboxRecord record, boolean retryable, String failureCode) {
        boolean willRetry = outboxService.recordFailure(record, workerId, retryable, failureCode);
        log.warn(
                "Email delivery attempt failed; eventId={}, templateType={}, attempt={}, failureCode={}, retryable={}",
                record.eventId(),
                record.templateType(),
                record.attemptCount(),
                failureCode,
                willRetry);
    }
}
