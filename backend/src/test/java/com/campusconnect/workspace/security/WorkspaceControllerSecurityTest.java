package com.campusconnect.workspace.security;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import com.campusconnect.workspace.controller.WorkspaceController;
import com.campusconnect.workspace.dto.AdminDashboardResponse;
import com.campusconnect.workspace.dto.OpportunityPageResponse;
import com.campusconnect.workspace.dto.StudentDashboardResponse;
import com.campusconnect.workspace.service.WorkspaceService;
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

@WebMvcTest(controllers = WorkspaceController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    WorkspaceControllerSecurityTest.TestBeans.class
})
class WorkspaceControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkspaceService workspaceService;

    @BeforeEach
    void clearServiceInteractions() {
        clearInvocations(workspaceService);
    }

    @Test
    void readsStudentWorkspaceEndpointsUsingTheAuthenticatedSubject() throws Exception {
        when(workspaceService.studentDashboard(42L))
                .thenReturn(new StudentDashboardResponse(0, 0, 0, 0, 0, 0, Map.of()));
        when(workspaceService.listOpportunities(42L)).thenReturn(List.of());
        when(workspaceService.listApplications(42L)).thenReturn(List.of());
        when(workspaceService.listStudentMeetings(42L)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/student/dashboard")
                        .param("userId", "99")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/student/opportunities")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/student/applications")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/student/meetings")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());

        verify(workspaceService).studentDashboard(42L);
        verify(workspaceService).listOpportunities(42L);
        verify(workspaceService).listApplications(42L);
        verify(workspaceService).listStudentMeetings(42L);
    }

    @Test
    void deniesNonStudentRolesBeforeCallingWorkspaceService() throws Exception {
        mockMvc.perform(get("/api/v1/student/dashboard")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/student/opportunities")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/student/applications")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/student/meetings")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(workspaceService);
    }

    @Test
    void allowsStudentOpportunitySearchOnlyForStudentRole() throws Exception {
        when(workspaceService.searchOpportunities(
                42L, "java", null, null, null, "REMOTE", null, null, "OPEN", 0, 12))
                .thenReturn(new OpportunityPageResponse(List.of(), 0, 12, 0, 0));

        mockMvc.perform(get("/api/v1/student/opportunities/search")
                        .param("search", "java")
                        .param("workMode", "REMOTE")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/student/opportunities/search")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/student/opportunities/search"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void allowsAdminDashboardOnlyForAdminRole() throws Exception {
        when(workspaceService.adminDashboard())
                .thenReturn(new AdminDashboardResponse(10, 2, 5, 3, 4, 2, 1));

        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk());
        verify(workspaceService).adminDashboard();

        clearInvocations(workspaceService);
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(workspaceService);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        WorkspaceService workspaceService() {
            return mock(WorkspaceService.class);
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
