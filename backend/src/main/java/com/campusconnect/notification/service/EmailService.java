package com.campusconnect.notification.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;
import java.util.List;
import java.util.HexFormat;

import com.campusconnect.auth.port.verification.VerificationEmailPort;
import com.campusconnect.auth.port.verification.PasswordResetEmailPort;
import com.campusconnect.notification.email.EmailDeliveryPort;
import com.campusconnect.notification.email.EmailDeliveryRequest;
import com.campusconnect.notification.email.EmailOutboxService;
import com.campusconnect.notification.email.EmailTemplateType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
@Profile("!local-no-mail")
public class EmailService implements EmailDeliveryPort, VerificationEmailPort, PasswordResetEmailPort {

    private final EmailOutboxService outboxService;
    private final String frontendBaseUrl;

    public EmailService(
            EmailOutboxService outboxService,
            @Value("${campusconnect.frontend-base-url}") String frontendBaseUrl) {
        this.outboxService = Objects.requireNonNull(outboxService, "outboxService must not be null");
        this.frontendBaseUrl = Objects.requireNonNull(frontendBaseUrl, "frontendBaseUrl must not be null");
    }

    @Override
    public void enqueue(EmailDeliveryRequest request) {
        outboxService.enqueue(request);
    }

    @Override
    public void enqueueAll(List<EmailDeliveryRequest> requests) {
        outboxService.enqueueAll(requests);
    }

    @Override
    public void sendVerificationEmail(String recipientEmail, String recipientName, String rawToken) {
        Objects.requireNonNull(recipientEmail, "recipientEmail must not be null");
        Objects.requireNonNull(recipientName, "recipientName must not be null");
        Objects.requireNonNull(rawToken, "rawToken must not be null");
        String verificationUrl = UriComponentsBuilder.fromUriString(normalizedFrontendBaseUrl())
                .path("/verify-email")
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();
        enqueue(new EmailDeliveryRequest(
                "verification:" + tokenIdentity(rawToken),
                recipientEmail,
                recipientName,
                EmailTemplateType.VERIFICATION,
                "Verify your CampusConnect email",
                "Please verify your email address. This link expires in 24 hours. "
                        + "Your account remains pending until administrator approval.",
                "Verify email address",
                verificationUrl,
                java.util.Map.of()));
    }

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String recipientName, String rawToken) {
        Objects.requireNonNull(recipientEmail, "recipientEmail must not be null");
        Objects.requireNonNull(recipientName, "recipientName must not be null");
        Objects.requireNonNull(rawToken, "rawToken must not be null");
        String resetUrl = UriComponentsBuilder.fromUriString(normalizedFrontendBaseUrl())
                .path("/reset-password")
                .queryParam("token", rawToken)
                .build()
                .encode()
                .toUriString();
        enqueue(new EmailDeliveryRequest(
                "password-reset:" + tokenIdentity(rawToken),
                recipientEmail,
                recipientName,
                EmailTemplateType.PASSWORD_RESET,
                "Reset your CampusConnect password",
                "Use the button below to choose a new password. This link expires in one hour "
                        + "and can only be used once. If you did not request a reset, ignore this email.",
                "Reset password",
                resetUrl,
                java.util.Map.of()));
    }

    private String normalizedFrontendBaseUrl() {
        return frontendBaseUrl.replaceAll("/+$", "");
    }

    private static String tokenIdentity(String rawToken) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the Java runtime.", exception);
        }
    }
}
