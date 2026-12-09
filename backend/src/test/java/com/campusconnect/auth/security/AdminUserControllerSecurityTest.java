package com.campusconnect.auth.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import com.campusconnect.auth.controller.AdminUserController;
import com.campusconnect.auth.dto.AdminUserPageResponse;
import com.campusconnect.auth.dto.AdminUserResponse;
import com.campusconnect.auth.service.AdminUserService;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = AdminUserController.class)
@Import({
    SecurityConfig.class,
    RequestIdFilter.class,
    AdminUserControllerSecurityTest.TestBeans.class
})
class AdminUserControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminUserService adminUserService;

    @BeforeEach
    void clearServiceInteractions() {
        clearInvocations(adminUserService);
    }

    @Test
    void rejectsNonAdminOnAdminUserEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(adminUserService);
    }

    @Test
    void acceptsAdminAndReturnsPaginatedUserList() throws Exception {
        when(adminUserService.listUsers(0, 20, null, null, null))
                .thenReturn(new AdminUserPageResponse(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.users").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void takesTransitionActorFromJwtPrincipal() throws Exception {
        AdminUserResponse response = new AdminUserResponse(
                91L, "Alex Student", "alex@example.test", null, "STUDENT", "ACTIVE",
                null, null, null, null, 42L, null, null);
        when(adminUserService.approve(eq(91L), eq(42L), eq("admin@example.test"),
                eq("ADMIN"), eq("Approved")))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/admin/users/91/approval")
                        .header("Authorization", "Bearer ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("ACTIVE"));

        verify(adminUserService).approve(
                91L, 42L, "admin@example.test", "ADMIN", "Approved");
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        AdminUserService adminUserService() {
            return mock(AdminUserService.class);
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
}
