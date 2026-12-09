package com.campusconnect.auth.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import com.campusconnect.auth.security.authorization.AdminOnly;
import com.campusconnect.auth.security.authorization.FacultyOnly;
import com.campusconnect.auth.security.authorization.StudentOnly;
import com.campusconnect.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = JwtRoleAuthorizationTest.TestController.class)
@Import({
    SecurityConfig.class,
    JwtRoleAuthorizationTest.TestJwtConfiguration.class,
    JwtRoleAuthorizationTest.TestController.class
})
class JwtRoleAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsUnauthenticatedRequestsAndAcceptsValidAuthenticatedRequests() throws Exception {
        mockMvc.perform(get("/api/v1/test/protected"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/test/protected")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());
    }

    @Test
    void keepsLoginRegistrationAndHealthEndpointsPublic() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/auth/register")).andExpect(status().isOk());
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());
    }

    @Test
    void adminOnlyAccessRejectsFacultyAndStudent() throws Exception {
        mockMvc.perform(get("/api/v1/test/admin")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/test/admin")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/test/admin")
                        .header("Authorization", "Bearer ADMIN"))
                .andExpect(status().isOk());
    }

    @Test
    void facultyOnlyAccessRejectsStudent() throws Exception {
        mockMvc.perform(get("/api/v1/test/faculty")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/test/faculty")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isOk());
    }

    @Test
    void studentOnlyAccessRejectsFaculty() throws Exception {
        mockMvc.perform(get("/api/v1/test/student")
                        .header("Authorization", "Bearer FACULTY"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/test/student")
                        .header("Authorization", "Bearer STUDENT"))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsRoleClaimsOutsideTheSupportedSet() throws Exception {
        mockMvc.perform(get("/api/v1/test/protected")
                        .header("Authorization", "Bearer ROLE_ADMIN"))
                .andExpect(status().isUnauthorized());
    }

    @TestConfiguration
    static class TestJwtConfiguration {

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                Instant issuedAt = Instant.now().minusSeconds(1);
                return Jwt.withTokenValue(token)
                        .header("alg", "HS256")
                        .subject("42")
                        .claim("role", token)
                        .issuedAt(issuedAt)
                        .expiresAt(issuedAt.plusSeconds(60))
                        .build();
            };
        }
    }

    @RestController
    public static class TestController {

        @GetMapping("/api/v1/test/protected")
        public String protectedEndpoint() {
            return "protected";
        }

        @AdminOnly
        @GetMapping("/api/v1/test/admin")
        public String adminEndpoint() {
            return "admin";
        }

        @FacultyOnly
        @GetMapping("/api/v1/test/faculty")
        public String facultyEndpoint() {
            return "faculty";
        }

        @StudentOnly
        @GetMapping("/api/v1/test/student")
        public String studentEndpoint() {
            return "student";
        }

        @PostMapping("/api/v1/auth/login")
        public String loginEndpoint() {
            return "login";
        }

        @PostMapping("/api/v1/auth/register")
        public String registrationEndpoint() {
            return "registration";
        }

        @GetMapping("/api/health")
        public String healthEndpoint() {
            return "UP";
        }
    }
}
