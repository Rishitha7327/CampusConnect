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
import java.util.List;

import com.campusconnect.academic.controller.AdminDepartmentController;
import com.campusconnect.academic.dto.DepartmentAdminResponse;
import com.campusconnect.academic.service.DepartmentManagementService;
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

@WebMvcTest(controllers = AdminDepartmentController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    AdminDepartmentControllerSecurityTest.TestBeans.class
})
class AdminDepartmentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DepartmentManagementService service;

    @BeforeEach
    void resetService() {
        reset(service);
    }

    @Test
    void adminCanListCreateEditAndChangeDepartmentStatus() throws Exception {
        when(service.listDepartments()).thenReturn(List.of(department(true)));
        when(service.createDepartment(
                        any(), eq(42L), eq("admin@example.test"), eq("ADMIN")))
                .thenReturn(department(true));
        when(service.updateDepartment(
                        eq(7), any(), eq(42L), eq("admin@example.test"), eq("ADMIN")))
                .thenReturn(department(true));
        when(service.setDepartmentActive(
                        7, false, 42L, "admin@example.test", "ADMIN"))
                .thenReturn(department(false));

        mockMvc.perform(get("/api/v1/admin/departments")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].code").value("SCI"))
                .andExpect(jsonPath("$.data[0].active").value(true));

        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(departmentJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Science"));

        mockMvc.perform(put("/api/v1/admin/departments/7")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(departmentJson()))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/admin/departments/7/status")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        verify(service).listDepartments();
        verify(service).createDepartment(
                any(), eq(42L), eq("admin@example.test"), eq("ADMIN"));
        verify(service).updateDepartment(
                eq(7), any(), eq(42L), eq("admin@example.test"), eq("ADMIN"));
        verify(service).setDepartmentActive(
                7, false, 42L, "admin@example.test", "ADMIN");
    }

    @Test
    void nonAdminCannotManageDepartments() throws Exception {
        mockMvc.perform(get("/api/v1/admin/departments")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer FACULTY")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(departmentJson()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void validatesDepartmentFieldsBeforeCallingTheService() throws Exception {
        mockMvc.perform(post("/api/v1/admin/departments")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "",
                                  "name": "",
                                  "description": "invalid"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        DepartmentManagementService departmentManagementService() {
            return mock(DepartmentManagementService.class);
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "HS256")
                    .subject("42")
                    .claim("email", "admin@example.test")
                    .claim("role", token)
                    .issuedAt(Instant.now().minusSeconds(1))
                    .expiresAt(Instant.now().plusSeconds(60))
                    .build();
        }
    }

    private DepartmentAdminResponse department(boolean active) {
        return new DepartmentAdminResponse(7, "SCI", "Science", null, active);
    }

    private String departmentJson() {
        return """
                {
                  "code": "SCI",
                  "name": "Science",
                  "description": "Science department"
                }
                """;
    }
}
