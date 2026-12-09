package com.campusconnect.notification.service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.auth.port.notification.NotificationRecipient;
import com.campusconnect.auth.port.notification.NotificationRecipientPort;
import com.campusconnect.notification.dto.NotificationPageResponse;
import com.campusconnect.notification.dto.NotificationPreferencesResponse;
import com.campusconnect.notification.dto.NotificationResponse;
import com.campusconnect.notification.email.EmailDeliveryPort;
import com.campusconnect.notification.email.EmailDeliveryRequest;
import com.campusconnect.notification.email.EmailTemplateType;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.notification.repository.NotificationPreferencesRepository;
import com.campusconnect.notification.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService implements NotificationEventPort {

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_PAGE_NUMBER = 1_000_000;

    private final NotificationRepository notificationRepository;
    private final NotificationPreferencesRepository preferencesRepository;
    private final NotificationRecipientPort recipientPort;
    private final EmailDeliveryPort emailDeliveryPort;
    private final URI frontendBaseUri;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationPreferencesRepository preferencesRepository,
            NotificationRecipientPort recipientPort,
            EmailDeliveryPort emailDeliveryPort,
            @Value("${campusconnect.frontend-base-url}") String frontendBaseUrl) {
        this.notificationRepository = Objects.requireNonNull(
                notificationRepository, "notificationRepository must not be null");
        this.preferencesRepository = Objects.requireNonNull(
                preferencesRepository, "preferencesRepository must not be null");
        this.recipientPort = Objects.requireNonNull(recipientPort, "recipientPort must not be null");
        this.emailDeliveryPort = Objects.requireNonNull(
                emailDeliveryPort, "emailDeliveryPort must not be null");
        String normalizedUrl = Objects.requireNonNull(frontendBaseUrl, "frontendBaseUrl must not be null")
                .replaceAll("/+$", "");
        this.frontendBaseUri = URI.create(normalizedUrl);
        if (frontendBaseUri.getHost() == null
                || !("http".equalsIgnoreCase(frontendBaseUri.getScheme())
                        || "https".equalsIgnoreCase(frontendBaseUri.getScheme()))) {
            throw new IllegalStateException("CampusConnect frontend URL must be an absolute HTTP(S) URL.");
        }
    }

    @Transactional
    @Override
    public void create(NotificationEvent event) {
        createAll(List.of(Objects.requireNonNull(event, "event must not be null")));
    }

    @Transactional
    @Override
    public void createAll(List<NotificationEvent> events) {
        Objects.requireNonNull(events, "events must not be null");
        if (events.isEmpty()) {
            return;
        }
        List<NotificationEvent> immutableEvents = List.copyOf(events);
        Set<Long> recipientIds = new LinkedHashSet<>();
        immutableEvents.forEach(event -> recipientIds.add(event.recipientUserId()));
        Map<Long, NotificationRecipient> recipients = recipientPort.findRecipients(recipientIds);
        Map<Long, NotificationPreferencesResponse> preferences =
                preferencesRepository.findForUsers(recipientIds);
        List<NotificationEvent> inAppEvents = new java.util.ArrayList<>();
        List<String> inAppEventHashes = new java.util.ArrayList<>();
        List<EmailDeliveryRequest> emailRequests = new java.util.ArrayList<>();

        for (NotificationEvent event : immutableEvents) {
            NotificationRecipient recipient = recipients.get(event.recipientUserId());
            if (recipient == null) {
                throw new ApiException(
                        HttpStatus.NOT_FOUND,
                        "NOTIFICATION_RECIPIENT_NOT_FOUND",
                        "The notification recipient was not found.");
            }
            NotificationPreferencesResponse recipientPreferences =
                    preferences.getOrDefault(
                            recipient.userId(), NotificationPreferencesResponse.defaults());
            EmailTemplateType emailTemplateType = event.emailTemplateType() == null
                    ? null
                    : EmailTemplateType.valueOf(event.emailTemplateType().name());
            String eventKeyHash = hash(event.type().name() + ":" + event.idempotencyKey());

            if (recipientPreferences.inAppEnabled()) {
                inAppEvents.add(event);
                inAppEventHashes.add(eventKeyHash);
            }

            if (emailTemplateType != null
                    && (isMandatorySecurityEmail(emailTemplateType)
                            || allowsEmail(recipientPreferences, event.type()))) {
                String absoluteActionUrl = event.actionUrl() == null
                        ? null
                        : frontendBaseUri.resolve(event.actionUrl()).toString();
                emailRequests.add(new EmailDeliveryRequest(
                        eventKeyHash,
                        recipient.email(),
                        recipient.name(),
                        emailTemplateType,
                        event.title(),
                        event.message(),
                        event.emailActionLabel(),
                        absoluteActionUrl,
                        event.emailDetails()));
            }
        }
        if (!inAppEvents.isEmpty()) {
            notificationRepository.createAllIfAbsent(inAppEvents, inAppEventHashes);
        }
        if (!emailRequests.isEmpty()) {
            if (emailRequests.size() == 1) {
                emailDeliveryPort.enqueue(emailRequests.getFirst());
            } else {
                emailDeliveryPort.enqueueAll(emailRequests);
            }
        }
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse list(long recipientUserId, int page, int size) {
        if (recipientUserId <= 0
                || page < 0
                || page > MAX_PAGE_NUMBER
                || size < 1
                || size > MAX_PAGE_SIZE) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_NOTIFICATION_PAGE",
                    "Notification page and size are outside supported limits.");
        }
        long offset = (long) page * size;
        List<NotificationResponse> notifications =
                notificationRepository.findForRecipient(recipientUserId, size, offset);
        long totalElements = notificationRepository.countForRecipient(recipientUserId);
        int totalPages = totalElements == 0
                ? 0
                : (int) ((totalElements + size - 1) / size);
        return new NotificationPageResponse(
                notifications, page, size, totalElements, totalPages);
    }

    @Transactional(readOnly = true)
    public long unreadCount(long recipientUserId) {
        return notificationRepository.countUnreadForRecipient(recipientUserId);
    }

    @Transactional
    public void markRead(long recipientUserId, long notificationId) {
        if (notificationRepository.markRead(recipientUserId, notificationId) == 0
                && !notificationRepository.existsForRecipient(recipientUserId, notificationId)) {
            throw notificationNotFound();
        }
    }

    @Transactional
    public int markAllRead(long recipientUserId) {
        return notificationRepository.markAllRead(recipientUserId);
    }

    @Transactional
    public void delete(long recipientUserId, long notificationId) {
        if (notificationRepository.deleteForRecipient(recipientUserId, notificationId) == 0) {
            throw notificationNotFound();
        }
    }

    @Transactional(readOnly = true)
    public NotificationPreferencesResponse preferences(long userId) {
        return preferencesRepository.findForUser(userId);
    }

    @Transactional
    public NotificationPreferencesResponse updatePreferences(
            long userId, NotificationPreferencesResponse preferences) {
        if (!recipientPort.exists(userId)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "NOTIFICATION_PREFERENCES_USER_NOT_FOUND",
                    "The notification preference owner was not found.");
        }
        preferencesRepository.save(userId, preferences);
        return preferences;
    }

    private static boolean allowsEmail(
            NotificationPreferencesResponse preferences, NotificationKind type) {
        if (!preferences.emailEnabled()) {
            return false;
        }
        return switch (type) {
            case MEETING -> preferences.meetingEmailsEnabled();
            case ANNOUNCEMENT -> preferences.announcementEmailsEnabled();
            case INTERNSHIP -> preferences.internshipEmailsEnabled();
            case ASSIGNMENT, SUBMISSION, EXAM, ATTENDANCE ->
                preferences.academicEmailsEnabled();
            case ACCOUNT -> preferences.accountEmailsEnabled();
            case MESSAGE, EVENT, SYSTEM -> true;
        };
    }

    private static boolean isMandatorySecurityEmail(
            EmailTemplateType templateType) {
        return templateType == EmailTemplateType.VERIFICATION
                || templateType == EmailTemplateType.PASSWORD_RESET;
    }

    private static ApiException notificationNotFound() {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "NOTIFICATION_NOT_FOUND",
                "The notification was not found.");
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}
