package com.campusconnect.notification.service;

import com.campusconnect.auth.port.verification.VerificationEmailPort;
import com.campusconnect.auth.port.verification.PasswordResetEmailPort;
import com.campusconnect.notification.email.EmailDeliveryPort;
import com.campusconnect.notification.email.EmailDeliveryRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.MailSendException;
import org.springframework.stereotype.Service;

@Service
@Profile("local-no-mail")
public class UnavailableVerificationEmailPort
        implements EmailDeliveryPort, VerificationEmailPort, PasswordResetEmailPort {

    @Override
    public void enqueue(EmailDeliveryRequest request) {
        throw new MailSendException("Email delivery is unavailable in local-no-mail mode.");
    }

    @Override
    public void sendVerificationEmail(String recipientEmail, String recipientName, String rawToken) {
        throw new MailSendException("Email delivery is unavailable in local-no-mail mode.");
    }

    @Override
    public void sendPasswordResetEmail(String recipientEmail, String recipientName, String rawToken) {
        throw new MailSendException("Email delivery is unavailable in local-no-mail mode.");
    }
}
