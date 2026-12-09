package com.campusconnect.notification.email;

import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local-no-mail")
public class EmailOutboxService {

    private final EmailOutboxRepository repository;
    private final EmailPayloadCipher payloadCipher;
    private final Clock clock;
    private final int batchSize;
    private final int leaseSeconds;
    private final int maxAttempts;
    private final int initialRetrySeconds;
    private final int maxRetrySeconds;

    @Autowired
    public EmailOutboxService(
            EmailOutboxRepository repository,
            EmailPayloadCipher payloadCipher,
            @Value("${campusconnect.email.outbox.batch-size:20}") int batchSize,
            @Value("${campusconnect.email.outbox.lease-seconds:60}") int leaseSeconds,
            @Value("${campusconnect.email.outbox.max-attempts:5}") int maxAttempts,
            @Value("${campusconnect.email.outbox.retry-initial-seconds:30}") int initialRetrySeconds,
            @Value("${campusconnect.email.outbox.retry-max-seconds:1800}") int maxRetrySeconds) {
        this(
                repository,
                payloadCipher,
                batchSize,
                leaseSeconds,
                maxAttempts,
                initialRetrySeconds,
                maxRetrySeconds,
                Clock.systemUTC());
    }

    EmailOutboxService(
            EmailOutboxRepository repository,
            EmailPayloadCipher payloadCipher,
            int batchSize,
            int leaseSeconds,
            int maxAttempts,
            int initialRetrySeconds,
            int maxRetrySeconds,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.payloadCipher = Objects.requireNonNull(payloadCipher, "payloadCipher must not be null");
        if (batchSize < 1 || leaseSeconds < 1 || maxAttempts < 1 || maxAttempts > 255
                || initialRetrySeconds < 1 || maxRetrySeconds < initialRetrySeconds) {
            throw new IllegalArgumentException("Email outbox settings are outside supported limits.");
        }
        this.batchSize = batchSize;
        this.leaseSeconds = leaseSeconds;
        this.maxAttempts = maxAttempts;
        this.initialRetrySeconds = initialRetrySeconds;
        this.maxRetrySeconds = maxRetrySeconds;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional
    public void enqueue(EmailDeliveryRequest request) {
        EmailOutboxRepository.EnqueueEntry entry = prepareEntry(request);
        repository.enqueue(
                entry.eventKeyHash(),
                entry.recipientReference(),
                entry.templateType(),
                entry.payload(),
                clock.instant());
    }

    @Transactional
    public void enqueueAll(List<EmailDeliveryRequest> requests) {
        Objects.requireNonNull(requests, "requests must not be null");
        if (requests.isEmpty()) {
            return;
        }
        List<EmailOutboxRepository.EnqueueEntry> entries = requests.stream()
                .map(this::prepareEntry)
                .toList();
        repository.enqueueAll(entries, clock.instant());
    }

    private EmailOutboxRepository.EnqueueEntry prepareEntry(EmailDeliveryRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String recipientEmail = normalizeAndValidateEmail(request.recipientEmail());
        if (request.idempotencyKey().isBlank()
                || request.idempotencyKey().length() > 512
                || request.title().isBlank()
                || request.message().isBlank()) {
            throw new IllegalArgumentException("Email event key, title, and message must not be blank.");
        }
        if (request.actionUrl() != null && !request.actionUrl().isBlank()) {
            validateActionUrl(request.actionUrl());
        }

        EmailPayload payload = new EmailPayload(
                recipientEmail,
                request.recipientName(),
                request.title(),
                request.message(),
                request.actionLabel(),
                request.actionUrl(),
                request.details());
        EncryptedEmailPayload encryptedPayload = payloadCipher.encrypt(payload);
        String recipientReference = sha256(recipientEmail.toLowerCase(Locale.ROOT));
        String eventKeyHash = sha256(
                request.templateType().name() + ":" + recipientReference + ":" + request.idempotencyKey());
        return new EmailOutboxRepository.EnqueueEntry(
                eventKeyHash,
                recipientReference,
                request.templateType(),
                encryptedPayload);
    }

    @Transactional
    public List<EmailOutboxRecord> claimDue(String workerId) {
        Instant now = clock.instant();
        return repository.claimDue(
                batchSize,
                maxAttempts,
                workerId,
                now,
                now.plusSeconds(leaseSeconds));
    }

    @Transactional
    public void markSent(EmailOutboxRecord record, String workerId) {
        if (!repository.markSent(record.eventId(), workerId, clock.instant())) {
            throw new IllegalStateException("Email outbox lease is no longer owned by this worker.");
        }
    }

    @Transactional
    public boolean recordFailure(
            EmailOutboxRecord record,
            String workerId,
            boolean retryable,
            String failureCode) {
        if (!retryable || record.attemptCount() >= maxAttempts) {
            if (!repository.markFailed(record.eventId(), workerId, failureCode)) {
                throw new IllegalStateException("Email outbox lease is no longer owned by this worker.");
            }
            return false;
        }

        long multiplier = 1L << Math.min(record.attemptCount() - 1, 30);
        long retrySeconds = Math.min(maxRetrySeconds, (long) initialRetrySeconds * multiplier);
        Instant nextAttemptAt = clock.instant().plus(Duration.ofSeconds(retrySeconds));
        if (!repository.markRetry(record.eventId(), workerId, nextAttemptAt, failureCode)) {
            throw new IllegalStateException("Email outbox lease is no longer owned by this worker.");
        }
        return true;
    }

    private static String normalizeAndValidateEmail(String email) {
        String normalized = email.trim();
        try {
            InternetAddress address = new InternetAddress(normalized, true);
            address.validate();
            if (normalized.isEmpty() || normalized.indexOf('\r') >= 0 || normalized.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("Email recipient address is invalid.");
            }
            return address.getAddress();
        } catch (AddressException exception) {
            throw new IllegalArgumentException("Email recipient address is invalid.", exception);
        }
    }

    private static void validateActionUrl(String actionUrl) {
        try {
            URI uri = URI.create(actionUrl);
            if (!("https".equalsIgnoreCase(uri.getScheme())
                    || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null
                    || actionUrl.indexOf('\r') >= 0
                    || actionUrl.indexOf('\n') >= 0) {
                throw new IllegalArgumentException("Email action URL must be an absolute HTTP(S) URL.");
            }
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Email action URL must be an absolute HTTP(S) URL.", exception);
        }
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}
