package com.campusconnect.auth.controller;

import com.campusconnect.auth.dto.LoginRequest;
import com.campusconnect.auth.dto.LoginResponse;
import com.campusconnect.auth.dto.PasswordResetRequest;
import com.campusconnect.auth.dto.ResetPasswordRequest;
import com.campusconnect.auth.dto.ResendVerificationRequest;
import com.campusconnect.auth.dto.RegistrationRequest;
import com.campusconnect.auth.dto.RegistrationResponse;
import com.campusconnect.auth.service.AuthService;
import com.campusconnect.auth.service.EmailVerificationService;
import com.campusconnect.auth.service.PasswordRecoveryService;
import com.campusconnect.auth.service.RegistrationService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Exposes the public login, registration, email-verification, and password-recovery API. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;
    private final EmailVerificationService emailVerificationService;
    private final PasswordRecoveryService passwordRecoveryService;

    public AuthController(
            AuthService authService,
            RegistrationService registrationService,
            EmailVerificationService emailVerificationService,
            PasswordRecoveryService passwordRecoveryService) {
        this.authService = authService;
        this.registrationService = registrationService;
        this.emailVerificationService = emailVerificationService;
        this.passwordRecoveryService = passwordRecoveryService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(authService.login(request), requestId);
    }

    @PostMapping("/register")
    public ApiResponse<RegistrationResponse> register(
            @Valid @RequestBody RegistrationRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(registrationService.register(request), requestId);
    }

    @PostMapping("/resend-verification")
    public ApiResponse<String> resendVerification(
            @Valid @RequestBody ResendVerificationRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        registrationService.resendVerification(request.email());
        return ApiResponse.of(
                "If an unverified account exists for this email, the verification request has been received.",
                requestId);
    }

    @PostMapping("/password-reset-requests")
    public ApiResponse<String> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        passwordRecoveryService.requestPasswordReset(request.email());
        return ApiResponse.of(
                "If an account exists for this email, password reset instructions will be sent.",
                requestId);
    }

    @PostMapping("/password-resets")
    public ApiResponse<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        passwordRecoveryService.resetPassword(request.token(), request.newPassword());
        return ApiResponse.of("Password updated successfully.", requestId);
    }

    @GetMapping("/verify-email")
    public ApiResponse<String> verifyEmail(
            @RequestParam("token") String token,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        emailVerificationService.verifyEmail(token);
        return ApiResponse.of(
                "Email verified. Your account is pending administrator approval.",
                requestId);
    }
}
