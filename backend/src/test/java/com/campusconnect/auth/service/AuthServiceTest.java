package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;

import com.campusconnect.auth.dto.LoginRequest;
import com.campusconnect.auth.dto.LoginResponse;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

class AuthServiceTest {

    private static final String EMAIL = "student@example.test";
    private static final String RAW_PASSWORD = "correct-password";
    private static final String PASSWORD_HASH = "$2a$12$test-hash";
    private static final Instant EXPIRES_AT = Instant.parse("2026-11-14T13:00:00Z");

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);
    private final AuthService authService = new AuthService(userRepository, passwordEncoder, jwtService);

    private User user;

    @BeforeEach
    void setUp() {
        user = mock(User.class);
        when(user.getUserId()).thenReturn(42L);
        when(user.getName()).thenReturn("Test Student");
        when(user.getEmail()).thenReturn(EMAIL);
        when(user.getPasswordHash()).thenReturn(PASSWORD_HASH);
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.getEmailVerifiedAt()).thenReturn(LocalDateTime.parse("2026-01-01T00:00:00"));
        when(user.getAccountStatus()).thenReturn(AccountStatus.ACTIVE);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(true);
        when(jwtService.generateAccessToken(42L, EMAIL, "STUDENT")).thenReturn("signed-access-token");
        Jwt decodedToken = Jwt.withTokenValue("signed-access-token")
                .header("alg", "HS256")
                .subject("42")
                .issuedAt(Instant.parse("2026-11-14T12:45:00Z"))
                .expiresAt(EXPIRES_AT)
                .build();
        when(jwtService.validateAccessToken("signed-access-token")).thenReturn(decodedToken);
    }

    @Test
    void returnsDatabaseIdentityAndGeneratedBearerToken() {
        LoginResponse response = authService.login(new LoginRequest(EMAIL, RAW_PASSWORD));

        assertThat(response).isEqualTo(new LoginResponse(
                42L, "Test Student", EMAIL, "STUDENT", "signed-access-token", "Bearer", EXPIRES_AT));
        verify(passwordEncoder).matches(RAW_PASSWORD, PASSWORD_HASH);
        verify(jwtService).generateAccessToken(42L, EMAIL, "STUDENT");
        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void unknownEmailAndWrongPasswordUseTheSameInvalidCredentialsError() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertApiError(new LoginRequest(EMAIL, RAW_PASSWORD), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        verify(passwordEncoder, never()).matches(RAW_PASSWORD, PASSWORD_HASH);
        verify(jwtService, never()).generateAccessToken(42L, EMAIL, "STUDENT");
    }

    @Test
    void wrongPasswordDoesNotGenerateToken() {
        when(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).thenReturn(false);

        assertApiError(new LoginRequest(EMAIL, RAW_PASSWORD), HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        verify(jwtService, never()).generateAccessToken(42L, EMAIL, "STUDENT");
    }

    @Test
    void unverifiedEmailCannotLogin() {
        when(user.getEmailVerifiedAt()).thenReturn(null);

        assertApiError(new LoginRequest(EMAIL, RAW_PASSWORD), HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED");
        verify(jwtService, never()).generateAccessToken(42L, EMAIL, "STUDENT");
    }

    @Test
    void inactiveAccountCannotLogin() {
        when(user.getAccountStatus()).thenReturn(AccountStatus.SUSPENDED);

        assertApiError(new LoginRequest(EMAIL, RAW_PASSWORD), HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE");
        verify(jwtService, never()).generateAccessToken(42L, EMAIL, "STUDENT");
    }

    private void assertApiError(LoginRequest request, HttpStatus status, String code) {
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(status);
                    assertThat(apiException.getCode()).isEqualTo(code);
                });
    }
}
