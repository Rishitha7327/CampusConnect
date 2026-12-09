package com.campusconnect.notification.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import com.campusconnect.notification.dto.NotificationPageResponse;
import com.campusconnect.notification.dto.NotificationPreferencesResponse;
import com.campusconnect.notification.dto.NotificationResponse;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.notification.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = NotificationController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    NotificationControllerSecurityTest.TestBeans.class
})
class NotificationControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationService notificationService;

    @BeforeEach
    void resetService() {
        reset(notificationService);
    }

    @Test
    void requiresAuthenticationForNotificationEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(notificationService);
    }

    @Test
    void derivesRecipientFromJwtAndDoesNotUseClientSuppliedUserId() throws Exception {
        when(notificationService.list(42L, 0, 10))
                .thenReturn(new NotificationPageResponse(
                        List.of(new NotificationResponse(
                                6L,
                                "Meeting update",
                                "Your meeting was accepted.",
                                NotificationKind.MEETING,
                                "MEETING",
                                123L,
                                false,
                                Instant.parse("2026-03-10T12:00:00Z"),
                                null,
                                "/student/meetings/123")),
                        0, 10, 1, 1));

        mockMvc.perform(get("/api/v1/notifications")
                        .queryParam("page", "0")
                        .queryParam("size", "10")
                        .queryParam("userId", "99")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.notifications[0].notificationId").value(6))
                .andExpect(jsonPath("$.data.notifications[0].read").value(false));

        verify(notificationService).list(42L, 0, 10);
    }

    @Test
    void validatesPaginationAndUsesJwtOwnerForPreferenceWritesAndDeletes() throws Exception {
        mockMvc.perform(get("/api/v1/notifications")
                        .queryParam("page", "-1")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isBadRequest());

        NotificationPreferencesResponse updated =
                new NotificationPreferencesResponse(true, false, true, false, true, true, true);
        when(notificationService.updatePreferences(eq(42L), any()))
                .thenReturn(updated);
        mockMvc.perform(put("/api/v1/notifications/preferences")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "inAppEnabled": true,
                                  "emailEnabled": false,
                                  "meetingEmailsEnabled": true,
                                  "announcementEmailsEnabled": false,
                                  "internshipEmailsEnabled": true,
                                  "academicEmailsEnabled": true,
                                  "accountEmailsEnabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.emailEnabled").value(false));

        mockMvc.perform(delete("/api/v1/notifications/99")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());

        verify(notificationService).updatePreferences(42L, updated);
        verify(notificationService).delete(42L, 99L);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        NotificationService notificationService() {
            return mock(NotificationService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "student@example.test")
                    .claim("role", "STUDENT")
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }
}
