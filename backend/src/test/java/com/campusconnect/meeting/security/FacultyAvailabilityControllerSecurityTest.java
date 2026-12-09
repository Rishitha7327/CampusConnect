package com.campusconnect.meeting.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.config.SecurityConfig;
import com.campusconnect.meeting.controller.FacultyAvailabilityController;
import com.campusconnect.meeting.controller.StudentFacultyAvailabilityController;
import com.campusconnect.meeting.dto.AvailabilitySlotResponse;
import com.campusconnect.meeting.dto.AvailabilityStatus;
import com.campusconnect.meeting.service.FacultyAvailabilityService;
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

@WebMvcTest(controllers = {
    FacultyAvailabilityController.class,
    StudentFacultyAvailabilityController.class
})
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    FacultyAvailabilityControllerSecurityTest.TestBeans.class
})
class FacultyAvailabilityControllerSecurityTest {

    private static final LocalDate SLOT_DATE = LocalDate.of(2026, 11, 16);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FacultyAvailabilityService service;

    @BeforeEach
    void clearServiceInteractions() {
        reset(service);
    }

    @Test
    void allowsFacultyToReadAndCreateTheirOwnAvailability() throws Exception {
        when(service.listMyAvailability(42L, null, null)).thenReturn(List.of());
        when(service.createSlot(org.mockito.ArgumentMatchers.eq(42L), any()))
                .thenReturn(slotResponse(1L, AvailabilityStatus.AVAILABLE));

        mockMvc.perform(get("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());

        mockMvc.perform(post("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer FACULTY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slotDate": "2026-11-16",
                                  "startTime": "09:00",
                                  "endTime": "10:00",
                                  "locationNote": "Room 204"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"));

        verify(service).listMyAvailability(42L, null, null);
        verify(service).createSlot(org.mockito.ArgumentMatchers.eq(42L), any());
    }

    @Test
    void rejectsFacultyTokenWithNonNumericUserSubject() throws Exception {
        mockMvc.perform(get("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer FACULTY_BAD_SUBJECT"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_AUTHENTICATED_USER"));

        verifyNoInteractions(service);
    }

    @Test
    void returnsNotFoundWhenAuthenticatedFacultyHasNoProfile() throws Exception {
        when(service.listMyAvailability(42L, null, null))
                .thenThrow(new ResourceNotFoundException(
                        "FACULTY_PROFILE_NOT_FOUND",
                        "No faculty profile is configured for this account."));

        mockMvc.perform(get("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FACULTY_PROFILE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value(
                        "No faculty profile is configured for this account."));

        verify(service).listMyAvailability(42L, null, null);
    }

    @Test
    void deniesStudentsAndAdminsFacultyAvailabilityManagement() throws Exception {
        mockMvc.perform(get("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/faculty/availability")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "slotDate": "2026-11-16",
                          "startTime": "09:00",
                          "endTime": "10:00"
                        }
                        """))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/faculty/availability/1")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "slotDate": "2026-11-16",
                          "startTime": "09:00",
                          "endTime": "10:00"
                        }
                        """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/faculty/availability/1")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void allowsStudentsToReadAvailabilityForASelectedFacultyAndDate() throws Exception {
        when(service.listFacultyAvailability(18L, SLOT_DATE))
                .thenReturn(List.of(slotResponse(4L, AvailabilityStatus.BOOKED)));

        mockMvc.perform(get("/api/v1/student/faculty/18/availability")
                        .header("Authorization", "Bearer STUDENT")
                        .param("date", "2026-11-16"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("BOOKED"));

        verify(service).listFacultyAvailability(18L, SLOT_DATE);
    }

    @Test
    void deniesFacultyAndAdminsStudentAvailabilityEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/student/faculty/18/availability")
                        .header("Authorization", "Bearer FACULTY")
                        .param("date", "2026-11-16"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/student/faculty/18/availability")
                        .header("Authorization", "Bearer ADMIN")
                        .param("date", "2026-11-16"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void requiresAValidDateForStudentAvailability() throws Exception {
        mockMvc.perform(get("/api/v1/student/faculty/18/availability")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/student/faculty/18/availability")
                        .header("Authorization", "Bearer STUDENT")
                        .param("date", "2026-13-41"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        FacultyAvailabilityService facultyAvailabilityService() {
            return mock(FacultyAvailabilityService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                String subject = token.equals("FACULTY_BAD_SUBJECT") ? "not-a-number" : "42";
                String role = token.startsWith("FACULTY") ? "FACULTY" : token;
                return Jwt.withTokenValue(token)
                        .header("alg", "HS256")
                        .subject(subject)
                        .claim("email", "user@example.test")
                        .claim("role", role)
                        .issuedAt(Instant.now().minusSeconds(1))
                        .expiresAt(Instant.now().plusSeconds(60))
                        .build();
            };
        }
    }

    private AvailabilitySlotResponse slotResponse(Long slotId, AvailabilityStatus status) {
        return new AvailabilitySlotResponse(
                slotId,
                42L,
                SLOT_DATE,
                LocalTime.of(9, 0),
                LocalTime.of(10, 0),
                "Room 204",
                true,
                status == AvailabilityStatus.BOOKED,
                status);
    }
}
