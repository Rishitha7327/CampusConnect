package com.campusconnect.auth.service;

import java.util.Objects;

import com.campusconnect.auth.dto.RegistrationRequest;
import com.campusconnect.auth.dto.RegistrationResponse;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final AccountNotificationPort accountNotificationPort;

    public RegistrationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            EmailVerificationService emailVerificationService,
            AccountNotificationPort accountNotificationPort) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder must not be null");
        this.emailVerificationService = Objects.requireNonNull(
                emailVerificationService, "emailVerificationService must not be null");
        this.accountNotificationPort = Objects.requireNonNull(
                accountNotificationPort, "accountNotificationPort must not be null");
    }

    @Transactional
    public RegistrationResponse register(RegistrationRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        Role role = request.requestedRole();
        if (role != Role.STUDENT && role != Role.FACULTY) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST, "ROLE_NOT_ALLOWED",
                    "Public registration is limited to STUDENT and FACULTY roles.");
        }

        String email = request.email().trim();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED",
                    "An account with this email address already exists.");
        }

        String passwordHash = passwordEncoder.encode(request.password());
        User user = new User(
                request.name(), email, passwordHash, role, AccountStatus.PENDING);
        user.setPhone(request.phone());
        User savedUser = userRepository.save(user);
        try {
            emailVerificationService.sendVerificationEmail(savedUser);
        } catch (MailException exception) {
            // Propagating the failure lets the surrounding transaction roll back the pending account.
            logMailFailure(exception);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "VERIFICATION_EMAIL_FAILED",
                    "Registration could not be completed because the verification email could not be sent.",
                    exception);
        }
        notifyRegistration(savedUser);
        return new RegistrationResponse(
                savedUser.getUserId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole().name(),
                savedUser.getAccountStatus().name());
    }

    public void resendVerification(String email) {
        if (email == null || email.isBlank()) {
            return;
        }

        userRepository.findByEmail(email.trim())
                .filter(user -> user.getEmailVerifiedAt() == null)
                .filter(user -> user.getAccountStatus() == AccountStatus.PENDING)
                .filter(user -> user.getRole() == Role.STUDENT || user.getRole() == Role.FACULTY)
                .ifPresent(user -> {
                    try {
                        emailVerificationService.sendVerificationEmail(user);
                    } catch (MailException exception) {
                        logMailFailure(exception);
                    }
                });
    }

    private void logMailFailure(MailException exception) {
        Throwable rootCause = exception;
        while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
            rootCause = rootCause.getCause();
        }
        log.error(
                "Verification email delivery failed; exceptionType={}, rootCauseType={}",
                exception.getClass().getName(),
                rootCause.getClass().getName());
    }

    private void notifyRegistration(User user) {
        accountNotificationPort.registrationCompleted(
                user.getUserId(), user.getRole().name(), userRepository.findActiveAdministratorIds());
    }
}
