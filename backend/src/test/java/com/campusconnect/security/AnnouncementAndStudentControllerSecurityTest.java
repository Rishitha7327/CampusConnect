package com.campusconnect.security;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.campusconnect.announcement.controller.AdminAnnouncementController;
import com.campusconnect.announcement.controller.AnnouncementController;
import com.campusconnect.announcement.dto.AnnouncementPageResponse;
import com.campusconnect.announcement.service.AnnouncementService;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import com.campusconnect.profile.controller.AdminStudentController;
import com.campusconnect.profile.dto.AdminStudentDetailsResponse;
import com.campusconnect.profile.dto.AdminStudentPageResponse;
import com.campusconnect.profile.dto.StudentAcademicProgramOptionResponse;
import com.campusconnect.profile.dto.StudentAcademicProfileProvisionRequest;
import com.campusconnect.profile.service.AdminStudentService;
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
    AdminStudentController.class,
    AdminAnnouncementController.class,
    AnnouncementController.class
})
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    AnnouncementAndStudentControllerSecurityTest.TestBeans.class
})
class AnnouncementAndStudentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminStudentService adminStudentService;

    @Autowired
    private AnnouncementService announcementService;

    @BeforeEach
    void clearServiceInteractions() {
        clearInvocations(adminStudentService, announcementService);
    }

    @Test
    void restrictsStudentManagementToAdministrators() throws Exception {
        mockMvc.perform(get("/api/v1/admin/students")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminStudentService);
    }

    @Test
    void administratorCanListStudentsWithPagination() throws Exception {
        when(adminStudentService.listStudents(0, 20, null, null, null, null))
                .thenReturn(new AdminStudentPageResponse(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/admin/students")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.students").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(0));

        verify(adminStudentService).listStudents(0, 20, null, null, null, null);
    }

    @Test
    void restrictsAcademicProfileProvisioningToAdministrators() throws Exception {
        mockMvc.perform(post("/api/v1/admin/students/42/academic-profile")
                        .header("Authorization", "Bearer STUDENT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentNumber": "ST-2024-0042",
                                  "departmentId": 7,
                                  "programId": 9,
                                  "currentSemesterNumber": 3,
                                  "admissionYear": 2024
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminStudentService);
    }

    @Test
    void restrictsAcademicProgramOptionsToAdministrators() throws Exception {
        mockMvc.perform(get("/api/v1/admin/students/academic-programs")
                        .param("departmentId", "7")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminStudentService);
    }

    @Test
    void administratorCanListActiveProgramsForASelectedDepartment() throws Exception {
        when(adminStudentService.listActiveProgramsByDepartment(7))
                .thenReturn(List.of(new StudentAcademicProgramOptionResponse(
                        9, "Computer Science", "CS")));

        mockMvc.perform(get("/api/v1/admin/students/academic-programs")
                        .param("departmentId", "7")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].programId").value(9))
                .andExpect(jsonPath("$.data[0].name").value("Computer Science"));

        verify(adminStudentService).listActiveProgramsByDepartment(7);
    }

    @Test
    void validatesAcademicProgramDepartmentIdBeforeCallingTheService() throws Exception {
        mockMvc.perform(get("/api/v1/admin/students/academic-programs")
                        .param("departmentId", "0")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(adminStudentService);
    }

    @Test
    void administratorCanProvisionAStudentAcademicProfile() throws Exception {
        when(adminStudentService.provisionAcademicProfile(
                        eq(42L),
                        any(StudentAcademicProfileProvisionRequest.class),
                        eq(42L),
                        eq("test@example.test"),
                        eq("ADMIN")))
                .thenReturn(new AdminStudentDetailsResponse(42L, null));

        mockMvc.perform(post("/api/v1/admin/students/42/academic-profile")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentNumber": "ST-2024-0042",
                                  "departmentId": 7,
                                  "programId": 9,
                                  "currentSemesterNumber": 3,
                                  "admissionYear": 2024
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(42));

        verify(adminStudentService).provisionAcademicProfile(
                eq(42L),
                any(StudentAcademicProfileProvisionRequest.class),
                eq(42L),
                eq("test@example.test"),
                eq("ADMIN"));
    }

    @Test
    void rejectsInvalidAcademicProfileProvisioningBeforeCallingTheService() throws Exception {
        mockMvc.perform(post("/api/v1/admin/students/42/academic-profile")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "studentNumber": " ",
                                  "departmentId": 0,
                                  "programId": -1,
                                  "currentSemesterNumber": 21,
                                  "admissionYear": 1800
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verifyNoInteractions(adminStudentService);
    }

    @Test
    void restrictsAdminAnnouncementManagementToAdministrators() throws Exception {
        mockMvc.perform(get("/api/v1/admin/announcements")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(announcementService);
    }

    @Test
    void allowsOnlyStudentAndFacultyRolesToReadTheAnnouncementFeed() throws Exception {
        mockMvc.perform(get("/api/v1/announcements")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isForbidden());

        when(announcementService.listVisible(42L, com.campusconnect.reference.enums.Role.FACULTY, 0, 20))
                .thenReturn(new AnnouncementPageResponse(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/announcements")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.announcements").isArray());

        verify(announcementService).listVisible(
                42L, com.campusconnect.reference.enums.Role.FACULTY, 0, 20);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        AdminStudentService adminStudentService() {
            return mock(AdminStudentService.class);
        }

        @Bean
        AnnouncementService announcementService() {
            return mock(AnnouncementService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "test@example.test")
                    .claim("role", token)
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }
}
