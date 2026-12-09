package com.campusconnect.notification.email;

import java.net.URI;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@EnabledIfSystemProperty(named = "campusconnect.smtp-smoke-test", matches = "true")
@EnabledIfEnvironmentVariable(
        named = "CAMPUSCONNECT_SMTP_SMOKE_TEST_AUTHORIZED",
        matches = "(?i)true")
class SmtpProviderSmokeTestIT {

    private static final Logger log = LoggerFactory.getLogger(SmtpProviderSmokeTestIT.class);

    @Test
    void sendsOneMessageOnlyToConfiguredTestRecipient() {
        String recipient = requiredEnvironmentVariable("CAMPUSCONNECT_SMTP_TEST_RECIPIENT");
        String host = requiredEnvironmentVariable("SPRING_MAIL_HOST");
        int port = parsePort(requiredEnvironmentVariable("SPRING_MAIL_PORT"));
        String senderAddress = requiredEnvironmentVariable("CAMPUSCONNECT_EMAIL_FROM");
        String frontendUrl = validateFrontendBaseUrl(
                requiredEnvironmentVariable("CAMPUSCONNECT_FRONTEND_BASE_URL"));
        boolean authenticationEnabled =
                parseBoolean("CAMPUSCONNECT_SMTP_AUTH_ENABLED", true);

        JavaMailSenderImpl javaMailSender = new JavaMailSenderImpl();
        javaMailSender.setHost(host);
        javaMailSender.setPort(port);
        javaMailSender.setUsername(authenticationEnabled
                ? requiredEnvironmentVariable("SPRING_MAIL_USERNAME")
                : optionalEnvironmentVariable("SPRING_MAIL_USERNAME"));
        javaMailSender.setPassword(authenticationEnabled
                ? requiredEnvironmentVariable("SPRING_MAIL_PASSWORD")
                : optionalEnvironmentVariable("SPRING_MAIL_PASSWORD"));
        javaMailSender.setDefaultEncoding("UTF-8");

        Properties mailProperties = javaMailSender.getJavaMailProperties();
        mailProperties.setProperty("mail.smtp.auth", Boolean.toString(authenticationEnabled));
        mailProperties.setProperty(
                "mail.smtp.starttls.enable",
                Boolean.toString(parseBoolean("CAMPUSCONNECT_SMTP_STARTTLS_ENABLED", true)));
        mailProperties.setProperty(
                "mail.smtp.starttls.required",
                Boolean.toString(parseBoolean("CAMPUSCONNECT_SMTP_STARTTLS_REQUIRED", true)));
        mailProperties.setProperty(
                "mail.smtp.ssl.enable",
                Boolean.toString(parseBoolean("CAMPUSCONNECT_SMTP_SSL_ENABLED", false)));
        mailProperties.setProperty(
                "mail.smtp.connectiontimeout",
                optionalEnvironmentVariable("CAMPUSCONNECT_SMTP_CONNECTION_TIMEOUT_MS", "5000"));
        mailProperties.setProperty(
                "mail.smtp.timeout",
                optionalEnvironmentVariable("CAMPUSCONNECT_SMTP_READ_TIMEOUT_MS", "5000"));
        mailProperties.setProperty(
                "mail.smtp.writetimeout",
                optionalEnvironmentVariable("CAMPUSCONNECT_SMTP_WRITE_TIMEOUT_MS", "5000"));

        EmailTemplateRenderer renderer = new EmailTemplateRenderer(
                new EmailTemplateConfiguration().emailHtmlTemplateEngine(),
                frontendUrl);
        SmtpEmailSender sender = new SmtpEmailSender(
                javaMailSender,
                renderer,
                host,
                senderAddress,
                optionalEnvironmentVariable("CAMPUSCONNECT_EMAIL_FROM_NAME", "CampusConnect"));
        EmailPayload payload = new EmailPayload(
                recipient,
                "SMTP test recipient",
                "CampusConnect SMTP smoke test",
                "This single message verifies SMTP provider acceptance.",
                "Open CampusConnect",
                frontendUrl + "/",
                Map.of());

        try {
            sender.send(EmailTemplateType.ANNOUNCEMENT, payload);
        } catch (RuntimeException exception) {
            throw new IllegalStateException(
                    "SMTP smoke send failed; exceptionType="
                            + exception.getClass().getName()
                            + ". Provider diagnostics are intentionally omitted.");
        }

        log.info("Authorized SMTP smoke message accepted by the configured provider; template=ANNOUNCEMENT");
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Required SMTP smoke-test setting is missing: " + name);
        }
        return value;
    }

    private static String optionalEnvironmentVariable(String name) {
        return optionalEnvironmentVariable(name, "");
    }

    private static String optionalEnvironmentVariable(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean parseBoolean(String name, boolean defaultValue) {
        String value = optionalEnvironmentVariable(name, Boolean.toString(defaultValue));
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalStateException("SMTP setting must be true or false: " + name);
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("SMTP port must be between 1 and 65535.");
        }
    }

    static String validateFrontendBaseUrl(String value) {
        if ("http://localhost:5173".equals(value)) {
            return value;
        }
        return requireHttpsOrigin(value);
    }

    private static String requireHttpsOrigin(String value) {
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Frontend base URL must be an absolute HTTPS origin.");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalStateException("Frontend base URL must be an absolute HTTPS origin.");
        }
        return value.replaceAll("/+$", "");
    }
}
