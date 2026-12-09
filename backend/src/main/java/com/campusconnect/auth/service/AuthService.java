package com.campusconnect.auth.service;

import java.time.Instant;
import java.util.Objects;

import com.campusconnect.auth.dto.LoginRequest;
import com.campusconnect.auth.dto.LoginResponse;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.AccountStatus;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder must not be null");
        this.jwtService = Objects.requireNonNull(jwtService, "jwtService must not be null");
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> invalidCredentials());

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        if (user.getEmailVerifiedAt() == null) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED",
                    "Email address must be verified before login.");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN, "ACCOUNT_NOT_ACTIVE",
                    "Account is not active.");
        }

        String accessToken = jwtService.generateAccessToken(
                user.getUserId(), user.getEmail(), user.getRole().name());
        Instant expiresAt = Objects.requireNonNull(
                jwtService.validateAccessToken(accessToken).getExpiresAt(),
                "Generated access token must have an expiration time");
        return new LoginResponse(
                user.getUserId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                accessToken,
                "Bearer",
                expiresAt);
    }

    private ApiException invalidCredentials() {
        return new ApiException(
                HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password.");
    }
}
