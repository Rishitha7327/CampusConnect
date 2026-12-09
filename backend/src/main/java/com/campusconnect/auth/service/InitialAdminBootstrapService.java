package com.campusconnect.auth.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import com.campusconnect.auth.entity.AdminProfile;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.AdminProfileRepository;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InitialAdminBootstrapService {

    private static final int PASSWORD_MIN_LENGTH = 12;
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository userRepository;
    private final AdminProfileRepository adminProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Autowired
    public InitialAdminBootstrapService(
            UserRepository userRepository,
            AdminProfileRepository adminProfileRepository,
            PasswordEncoder passwordEncoder) {
        this(userRepository, adminProfileRepository, passwordEncoder, Clock.systemUTC());
    }

    InitialAdminBootstrapService(
            UserRepository userRepository,
            AdminProfileRepository adminProfileRepository,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.adminProfileRepository = Objects.requireNonNull(
                adminProfileRepository, "adminProfileRepository must not be null");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional
    public AdminProfile createInitialAdmin(
            String name,
            String email,
            String administratorNumber,
            String designation,
            char[] password) {
        if (password == null) {
            throw new IllegalArgumentException("A password is required.");
        }

        try {
            String validName = requireText(name, 150, "Administrator name");
            String validEmail = validateEmail(email);
            String validAdministratorNumber =
                    requireText(administratorNumber, 30, "Administrator number");
            String validDesignation = requireText(designation, 100, "Designation");
            String rawPassword = validatePassword(password);

            List<String> adminRole = userRepository.lockAdminRoleForBootstrap();
            if (adminRole.isEmpty()) {
                throw new IllegalStateException(
                        "The ADMIN role is missing. Load the reference data before bootstrapping.");
            }
            if (userRepository.existsByRole(Role.ADMIN)) {
                throw new IllegalStateException(
                        "An ADMIN account already exists; initial bootstrap is disabled.");
            }
            if (userRepository.existsByEmail(validEmail)) {
                throw new IllegalArgumentException("An account already uses this email address.");
            }
            if (adminProfileRepository.existsByAdministratorNumber(validAdministratorNumber)) {
                throw new IllegalArgumentException("This administrator number is already in use.");
            }

            User user = new User(
                    validName,
                    validEmail,
                    passwordEncoder.encode(rawPassword),
                    Role.ADMIN,
                    AccountStatus.ACTIVE);
            user.setEmailVerifiedAt(LocalDateTime.now(clock));
            User savedUser = userRepository.save(user);

            return adminProfileRepository.save(new AdminProfile(
                    savedUser.getUserId(),
                    validAdministratorNumber,
                    validDesignation));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private String requireText(String value, int maxLength, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    field + " must be " + maxLength + " characters or fewer.");
        }
        return normalized;
    }

    private String validateEmail(String value) {
        String email = requireText(value, 255, "Email");
        try {
            InternetAddress address = new InternetAddress(email, true);
            address.validate();
            if (!email.equals(address.getAddress())) {
                throw new IllegalArgumentException("Email address is invalid.");
            }
        } catch (AddressException exception) {
            throw new IllegalArgumentException("Email address is invalid.", exception);
        }
        return email;
    }

    private String validatePassword(char[] password) {
        if (password.length < PASSWORD_MIN_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must contain at least " + PASSWORD_MIN_LENGTH + " characters.");
        }
        String rawPassword = new String(password);
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new IllegalArgumentException(
                    "Password must not exceed the BCrypt limit of 72 UTF-8 bytes.");
        }
        return rawPassword;
    }
}
