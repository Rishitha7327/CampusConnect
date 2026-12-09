package com.campusconnect.notification.email;

import java.nio.charset.StandardCharsets;
import java.io.UnsupportedEncodingException;
import java.util.Objects;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.MailParseException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Component
@Profile("!local-no-mail")
public class SmtpEmailSender {

    private final JavaMailSender mailSender;
    private final EmailTemplateRenderer templateRenderer;
    private final InternetAddress fromAddress;

    public SmtpEmailSender(
            JavaMailSender mailSender,
            EmailTemplateRenderer templateRenderer,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${campusconnect.email.from}") String fromAddress,
            @Value("${campusconnect.email.from-name:CampusConnect}") String fromName) {
        this.mailSender = Objects.requireNonNull(mailSender, "mailSender must not be null");
        this.templateRenderer = Objects.requireNonNull(templateRenderer, "templateRenderer must not be null");
        if (smtpHost.isBlank() || smtpHost.contains("${")) {
            throw new IllegalStateException("SPRING_MAIL_HOST must be configured for SMTP email delivery.");
        }
        if (fromName.indexOf('\r') >= 0 || fromName.indexOf('\n') >= 0) {
            throw new IllegalStateException("CampusConnect email sender name contains invalid characters.");
        }
        try {
            this.fromAddress = new InternetAddress(fromAddress, fromName, StandardCharsets.UTF_8.name());
            this.fromAddress.validate();
        } catch (AddressException | UnsupportedEncodingException exception) {
            throw new IllegalStateException("CampusConnect email sender address is invalid.", exception);
        }
    }

    public void send(EmailTemplateType templateType, EmailPayload payload) {
        RenderedEmail renderedEmail = templateRenderer.render(templateType, payload);
        try {
            var message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(new InternetAddress(payload.recipientEmail(), true));
            helper.setSubject(renderedEmail.subject());
            helper.setText(renderedEmail.text(), renderedEmail.html());
            mailSender.send(message);
        } catch (MessagingException exception) {
            throw new MailParseException("Email message could not be composed.", exception);
        }
    }
}
