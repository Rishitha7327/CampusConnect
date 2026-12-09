package com.campusconnect.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.campusconnect.notification.email.EmailDeliveryRequest;
import com.campusconnect.notification.email.EmailOutboxService;
import com.campusconnect.notification.email.EmailTemplateType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EmailServiceTest {

    private final EmailOutboxService outboxService = mock(EmailOutboxService.class);
    private final EmailService emailService =
            new EmailService(outboxService, "https://campus.test");

    @Test
    void queuesCampusConnectVerificationEmailWithHashedIdempotencyKey() {
        emailService.sendVerificationEmail("student@example.test", "Test Student", "safe-url-token");

        ArgumentCaptor<EmailDeliveryRequest> request =
                ArgumentCaptor.forClass(EmailDeliveryRequest.class);
        verify(outboxService).enqueue(request.capture());
        assertThat(request.getValue().recipientEmail()).isEqualTo("student@example.test");
        assertThat(request.getValue().templateType()).isEqualTo(EmailTemplateType.VERIFICATION);
        assertThat(request.getValue().title()).contains("Verify");
        assertThat(request.getValue().message())
                .contains("24 hours", "administrator approval");
        assertThat(request.getValue().actionUrl())
                .isEqualTo("https://campus.test/verify-email?token=safe-url-token");
        assertThat(request.getValue().idempotencyKey()).doesNotContain("safe-url-token");
    }

    @Test
    void queuesPasswordResetLinkWithSingleUseExpiryNotice() {
        emailService.sendPasswordResetEmail("student@example.test", "Test Student", "reset-token");

        ArgumentCaptor<EmailDeliveryRequest> request =
                ArgumentCaptor.forClass(EmailDeliveryRequest.class);
        verify(outboxService).enqueue(request.capture());
        assertThat(request.getValue().templateType()).isEqualTo(EmailTemplateType.PASSWORD_RESET);
        assertThat(request.getValue().actionUrl())
                .isEqualTo("https://campus.test/reset-password?token=reset-token");
        assertThat(request.getValue().message()).contains("one hour", "only be used once");
        assertThat(request.getValue().idempotencyKey()).doesNotContain("reset-token");
    }

}
