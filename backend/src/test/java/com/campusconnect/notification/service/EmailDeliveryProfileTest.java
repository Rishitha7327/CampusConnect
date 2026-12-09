package com.campusconnect.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.campusconnect.auth.port.verification.VerificationEmailPort;
import com.campusconnect.notification.email.EmailDeliveryPort;
import com.campusconnect.notification.email.EmailOutboxService;
import com.campusconnect.notification.email.EmailTemplateConfiguration;
import com.campusconnect.notification.email.EmailTemplateRenderer;
import com.campusconnect.notification.email.SmtpEmailSender;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;

class EmailDeliveryProfileTest {

    @Test
    void localNoMailStartsWithoutSmtpAndProvidesUnavailablePort() {
        try (ConfigurableApplicationContext context = start("local-no-mail")) {
            assertThat(context.getBeansOfType(JavaMailSender.class)).isEmpty();
            assertThat(context.getBeansOfType(EmailService.class)).isEmpty();
            VerificationEmailPort emailPort = context.getBean(VerificationEmailPort.class);
            assertThat(emailPort).isInstanceOf(UnavailableVerificationEmailPort.class);
            assertThatThrownBy(() -> emailPort.sendVerificationEmail(
                    "student@example.test", "Test Student", "not-logged"))
                    .isInstanceOf(MailException.class)
                    .hasMessageContaining("unavailable");
            assertThat(context.getBean(EmailDeliveryPort.class))
                    .isInstanceOf(UnavailableVerificationEmailPort.class);
        }
    }

    @Test
    void localMailCaptureStillCreatesTheSmtpEmailService() {
        try (ConfigurableApplicationContext context = start(
                "local-mail-capture",
                "--CAMPUSCONNECT_EMAIL_FROM=noreply@example.test",
                "--CAMPUSCONNECT_FRONTEND_BASE_URL=https://campus.example.test")) {
            assertThat(context.getBeansOfType(JavaMailSender.class)).hasSize(1);
            assertThat(context.getBean(VerificationEmailPort.class))
                    .isInstanceOf(EmailService.class);
        }
    }

    @Test
    void defaultProfileCreatesSmtpEmailServiceWhenConfigured() {
        try (ConfigurableApplicationContext context = start(
                null,
                "--SPRING_MAIL_HOST=mail.example.invalid",
                "--SPRING_MAIL_PORT=2525",
                "--SPRING_MAIL_USERNAME=test-user",
                "--SPRING_MAIL_PASSWORD=test-password",
                "--CAMPUSCONNECT_EMAIL_FROM=noreply@example.test",
                "--CAMPUSCONNECT_FRONTEND_BASE_URL=https://campus.example.test")) {
            assertThat(context.getBeansOfType(JavaMailSender.class)).hasSize(1);
            assertThat(context.getBean(VerificationEmailPort.class))
                    .isInstanceOf(EmailService.class);
        }
    }

    @Test
    void defaultProfileStillRequiresSmtpConfiguration() {
        assertThatThrownBy(() -> start(
                null,
                "--SPRING_MAIL_HOST=",
                "--SPRING_MAIL_PORT=2525",
                "--SPRING_MAIL_USERNAME=test-user",
                "--SPRING_MAIL_PASSWORD=test-password",
                "--CAMPUSCONNECT_EMAIL_FROM=noreply@example.test",
                "--CAMPUSCONNECT_FRONTEND_BASE_URL=https://campus.example.test"))
                .satisfies(exception -> {
                    Throwable rootCause = exception;
                    while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
                        rootCause = rootCause.getCause();
                    }
                    assertThat(rootCause).hasMessageContaining("SPRING_MAIL_HOST");
                });
    }

    private ConfigurableApplicationContext start(String profile, String... args) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().remove(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(
                StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);

        SpringApplicationBuilder builder = new SpringApplicationBuilder(MailTestApplication.class)
                .environment(environment)
                .web(WebApplicationType.NONE);
        if (profile != null) {
            builder.profiles(profile);
        }
        return builder.run(args);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class,
        SecurityAutoConfiguration.class,
        UserDetailsServiceAutoConfiguration.class
    })
    @Import({
        EmailService.class,
        UnavailableVerificationEmailPort.class,
        EmailTemplateConfiguration.class,
        EmailTemplateRenderer.class,
        SmtpEmailSender.class
    })
    static class MailTestApplication {

        @org.springframework.context.annotation.Bean
        EmailOutboxService emailOutboxService() {
            return mock(EmailOutboxService.class);
        }
    }
}
