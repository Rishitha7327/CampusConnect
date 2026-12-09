package com.campusconnect.profile.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.time.Instant;
import java.nio.charset.StandardCharsets;

import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import com.campusconnect.profile.controller.StudentProfileController;
import com.campusconnect.profile.dto.StudentProfileResponse;
import com.campusconnect.profile.dto.StudentProfilePictureContent;
import com.campusconnect.profile.dto.UpdateStudentProfileRequest;
import com.campusconnect.profile.service.StudentProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = StudentProfileController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    StudentProfileControllerSecurityTest.TestBeans.class
})
class StudentProfileControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentProfileService studentProfileService;

    @BeforeEach
    void clearServiceInteractions() {
        clearInvocations(studentProfileService);
    }

    @Test
    void deniesFacultyAndAdminAccess() throws Exception {
        mockMvc.perform(get("/api/v1/student/profile")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/student/profile")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/student/profile/picture")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void deniesRequestsWithoutAnAuthenticatedJwt() throws Exception {
        mockMvc.perform(get("/api/v1/student/profile"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void readsProfileUsingAuthenticatedJwtSubject() throws Exception {
        when(studentProfileService.getProfile(42L)).thenReturn(profile());

        mockMvc.perform(get("/api/v1/student/profile")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Alex Student"))
                .andExpect(jsonPath("$.data.email").value("alex@example.test"))
                .andExpect(jsonPath("$.data.studentNumber").value("ST-2026-0042"));

        verify(studentProfileService).getProfile(42L);
    }

    @Test
    void updatesPersonalFieldsUsingAuthenticatedJwtSubject() throws Exception {
        when(studentProfileService.updateProfile(
                org.mockito.ArgumentMatchers.eq(42L), any(UpdateStudentProfileRequest.class)))
                .thenReturn(profile());

        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 99,
                                  "fullName": "Alex Student",
                                  "phone": "555-0101",
                                  "dateOfBirth": "2004-05-06",
                                  "address": "12 Campus Road",
                                  "profilePicture": "/images/alex.png",
                                  "role": "ADMIN",
                                  "accountStatus": "SUSPENDED",
                                  "studentNumber": "FORGED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Alex Student"))
                .andExpect(jsonPath("$.data.studentNumber").value("ST-2026-0042"));

        verify(studentProfileService).updateProfile(
                org.mockito.ArgumentMatchers.eq(42L), any(UpdateStudentProfileRequest.class));
    }

    @Test
    void rejectsInvalidProfileInputBeforeCallingTheService() throws Exception {
        mockMvc.perform(put("/api/v1/student/profile")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alex Student",
                                  "phone": "not a phone",
                                  "dateOfBirth": "2999-01-01",
                                  "address": "12 Campus Road"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(studentProfileService);
    }

    @Test
    void readsOnlyTheAuthenticatedStudentsProfilePicture() throws Exception {
        byte[] image = "image".getBytes(StandardCharsets.UTF_8);
        when(studentProfileService.getProfilePicture(42L))
                .thenReturn(new StudentProfilePictureContent("image/jpeg", image));

        mockMvc.perform(get("/api/v1/student/profile/picture")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(image));

        verify(studentProfileService).getProfilePicture(42L);
    }

    @Test
    void uploadsPictureForTheAuthenticatedStudent() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "image/png", new byte[] {1, 2, 3});
        when(studentProfileService.uploadProfilePicture(
                org.mockito.ArgumentMatchers.eq(42L), any()))
                .thenReturn(profile());

        mockMvc.perform(multipart("/api/v1/student/profile/picture")
                        .file(file)
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Alex Student"));

        verify(studentProfileService).uploadProfilePicture(
                org.mockito.ArgumentMatchers.eq(42L), any());
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        StudentProfileService studentProfileService() {
            return mock(StudentProfileService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "student@example.test")
                    .claim("role", token)
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }

    private StudentProfileResponse profile() {
        return new StudentProfileResponse(
                "Alex Student", "alex@example.test", "555-0101", "Active", "/images/alex.png",
                null, null, 82, "ST-2026-0042", "Computer Science", "CS",
                "Software Engineering", "BSE", "Undergraduate", 3, "A",
                "2024", "Fall", "Odd", "2026-2027");
    }
}
