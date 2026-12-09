package com.campusconnect.academic.security;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.campusconnect.academic.controller.FacultyDirectoryController;
import com.campusconnect.academic.dto.FacultyDirectoryPageResponse;
import com.campusconnect.academic.dto.FacultyProfileResponse;
import com.campusconnect.academic.service.FacultyDirectoryService;
import com.campusconnect.academic.dto.FacultyProfilePictureContent;
import com.campusconnect.academic.service.FacultyProfilePictureService;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(controllers = FacultyDirectoryController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    FacultyDirectoryControllerSecurityTest.TestBeans.class
})
class FacultyDirectoryControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FacultyDirectoryService facultyDirectoryService;

    @Autowired
    private FacultyProfilePictureService pictureService;

    @BeforeEach
    void clearServiceInteractions() {
        clearInvocations(facultyDirectoryService);
    }

    @Test
    void deniesFacultyAndAdminAccessToStudentDirectory() throws Exception {
        mockMvc.perform(get("/api/v1/student/faculty")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/student/faculty")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(facultyDirectoryService);
    }

    @Test
    void onlyStudentsCanReadPicturesOfListedFaculty() throws Exception {
        when(pictureService.getListedPicture(52L))
                .thenReturn(new FacultyProfilePictureContent(
                        "image/png", new byte[] {1, 2, 3}));

        mockMvc.perform(get("/api/v1/student/faculty/52/picture")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.valueOf("image/png")))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));

        mockMvc.perform(get("/api/v1/student/faculty/52/picture")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        verify(pictureService).getListedPicture(52L);
    }

    @Test
    void allowsStudentToSearchAndFilterDirectory() throws Exception {
        when(facultyDirectoryService.listFaculty(0, 20, "Ada", 7, "Professor", true))
                .thenReturn(new FacultyDirectoryPageResponse(
                        List.of(), List.of(), List.of("Professor"), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/student/faculty")
                        .header("Authorization", "Bearer STUDENT")
                        .param("search", "Ada")
                        .param("departmentId", "7")
                        .param("designation", "Professor")
                        .param("hasCabin", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.faculty").isArray())
                .andExpect(jsonPath("$.data.departments").isArray())
                .andExpect(jsonPath("$.data.designations[0]").value("Professor"));

        verify(facultyDirectoryService).listFaculty(0, 20, "Ada", 7, "Professor", true);
    }

    @Test
    void allowsStudentToOpenFacultyDetails() throws Exception {
        when(facultyDirectoryService.getFacultyProfile(52L)).thenReturn(new FacultyProfileResponse(
                52L, "Ada Lovelace", "ada@example.test", null, "Professor",
                7, "Computing", "PhD", null, null, null, false, null, null, null, null));

        mockMvc.perform(get("/api/v1/student/faculty/52")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Ada Lovelace"))
                .andExpect(jsonPath("$.data.email").value("ada@example.test"));

        verify(facultyDirectoryService).getFacultyProfile(52L);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        FacultyDirectoryService facultyDirectoryService() {
            return mock(FacultyDirectoryService.class);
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
                    .claim("email", "student@example.test")
                    .claim("role", token)
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }
}
