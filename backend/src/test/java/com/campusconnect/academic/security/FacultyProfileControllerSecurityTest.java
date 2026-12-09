package com.campusconnect.academic.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.campusconnect.academic.controller.AdminFacultyProfileController;
import com.campusconnect.academic.controller.FacultyProfileController;
import com.campusconnect.academic.dto.DepartmentOptionResponse;
import com.campusconnect.academic.dto.FacultyProfileAdminPageResponse;
import com.campusconnect.academic.dto.FacultyProfileCandidatePageResponse;
import com.campusconnect.academic.dto.FacultyProfileCandidateResponse;
import com.campusconnect.academic.dto.FacultyProfileRecordResponse;
import com.campusconnect.academic.service.FacultyProfilePictureService;
import com.campusconnect.academic.service.FacultyProfileService;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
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
    AdminFacultyProfileController.class,
    FacultyProfileController.class
})
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    FacultyProfileControllerSecurityTest.TestBeans.class
})
class FacultyProfileControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FacultyProfileService service;

    @BeforeEach
    void resetService() {
        reset(service);
    }

    @Test
    void adminCanListCandidatesDepartmentsAndProvisionExistingFaculty() throws Exception {
        when(service.listPendingProfiles(0, 20, null))
                .thenReturn(new FacultyProfileCandidatePageResponse(
                        List.of(new FacultyProfileCandidateResponse(
                                84L, "Dr. Example", "faculty@example.test", null)),
                        0, 20, 1, 1));
        when(service.listPendingProfiles(0, 20, "example"))
                .thenReturn(new FacultyProfileCandidatePageResponse(
                        List.of(new FacultyProfileCandidateResponse(
                                84L, "Dr. Example", "faculty@example.test", null)),
                        0, 20, 1, 1));
        when(service.listProfiles(0, 20, null))
                .thenReturn(new FacultyProfileAdminPageResponse(List.of(), 0, 20, 0, 0));
        when(service.listDepartments())
                .thenReturn(List.of(new DepartmentOptionResponse(7, "SCI", "Science")));
        when(service.createProfile(
                        eq(84L), any(), eq(42L), eq("user@example.test"), eq("ADMIN")))
                .thenReturn(profileResponse(84L));

        mockMvc.perform(get("/api/v1/admin/faculty-profiles/pending")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.candidates[0].userId").value(84));

        mockMvc.perform(get("/api/v1/admin/faculty-profiles/pending")
                        .queryParam("search", "example")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk());
        verify(service).listPendingProfiles(0, 20, "example");

        mockMvc.perform(get("/api/v1/admin/faculty-profiles")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profiles").isArray());

        mockMvc.perform(get("/api/v1/admin/faculty-profiles/departments")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].departmentId").value(7));

        mockMvc.perform(post("/api/v1/admin/faculty-profiles/84")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(84))
                .andExpect(jsonPath("$.data.facultyNumber").value("F-2042"));

        verify(service).createProfile(
                eq(84L), any(), eq(42L), eq("user@example.test"), eq("ADMIN"));
    }

    @Test
    void rejectsInvalidProfileFieldsBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/admin/faculty-profiles/84")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "facultyNumber": "",
                                  "departmentId": 0,
                                  "designation": "",
                                  "listedInDirectory": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void onlyAdminCanUseAdministrativeProvisioningEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/faculty-profiles/pending")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/faculty-profiles/84")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson()))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/admin/faculty-profiles/84")
                        .header("Authorization", "Bearer FACULTY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileJson()))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/admin/faculty-profiles/84/status")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void adminCanChangeFacultyProfileActivationStatus() throws Exception {
        when(service.setProfileActive(
                        84L, false, 42L, "user@example.test", "ADMIN"))
                .thenReturn(profileResponse(84L, false));

        mockMvc.perform(patch("/api/v1/admin/faculty-profiles/84/status")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        verify(service).setProfileActive(84L, false, 42L, "user@example.test", "ADMIN");
    }

    @Test
    void facultyCanOnlyRetrieveTheProfileForTheirJwtSubject() throws Exception {
        when(service.getProfile(42L)).thenReturn(profileResponse(42L));
        when(service.updateOwnProfessionalProfile(eq(42L), any()))
                .thenReturn(profileResponse(42L));

        mockMvc.perform(get("/api/v1/faculty/profile")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(42));

        verify(service).getProfile(42L);
        mockMvc.perform(put("/api/v1/faculty/profile")
                        .header("Authorization", "Bearer FACULTY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 99,
                                  "departmentId": 7,
                                  "designation": "Professor",
                                  "listedInDirectory": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(42));
        verify(service).updateOwnProfessionalProfile(eq(42L), any());

        mockMvc.perform(get("/api/v1/faculty/profile")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/faculty/profile")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "departmentId": 7,
                                  "designation": "Professor",
                                  "listedInDirectory": true
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/faculty/profile")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isForbidden());
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        FacultyProfileService facultyProfileService() {
            return mock(FacultyProfileService.class);
        }

        @Bean
        FacultyProfilePictureService facultyProfilePictureService() {
            return mock(FacultyProfilePictureService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "user@example.test")
                    .claim("role", token)
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }

    private FacultyProfileRecordResponse profileResponse(Long userId) {
        return profileResponse(userId, true);
    }

    private FacultyProfileRecordResponse profileResponse(Long userId, boolean active) {
        return new FacultyProfileRecordResponse(
                userId,
                "Dr. Example",
                "faculty@example.test",
                "F-2042",
                7,
                "SCI",
                "Science",
                "Professor",
                "Ph.D.",
                "Distributed systems",
                "Faculty biography",
                "Teaching and industry experience",
                "/api/v1/faculty/profile/picture",
                LocalDate.of(2020, 8, 1),
                true,
                "+1 555 0100",
                "North",
                "2",
                "204",
                "Near the library",
                active);
    }

    private String profileJson() {
        return """
                {
                  "facultyNumber": "F-2042",
                  "departmentId": 7,
                  "designation": "Professor",
                  "qualification": "Ph.D.",
                  "researchInterests": "Distributed systems",
                  "biography": "Faculty biography",
                  "joinedOn": "2020-08-01",
                  "listedInDirectory": true
                }
                """;
    }
}
