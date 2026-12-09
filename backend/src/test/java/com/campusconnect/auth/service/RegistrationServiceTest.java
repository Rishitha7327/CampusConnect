package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import com.campusconnect.auth.dto.RegistrationRequest;
import com.campusconnect.auth.dto.RegistrationResponse;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.springframework.mail.MailSendException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

class RegistrationServiceTest {

    private static final String EMAIL = "faculty@example.test";
    private static final String PASSWORD = "long-enough-password";
    private static final String HASH = "$2a$12$encoded-password-hash";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final EmailVerificationService emailVerificationService =
            mock(EmailVerificationService.class);
    private final AccountNotificationPort accountNotificationPort =
            mock(AccountNotificationPort.class);
    private final RegistrationService registrationService =
            new RegistrationService(
                    userRepository,
                    passwordEncoder,
                    emailVerificationService,
                    accountNotificationPort);

    private User savedUser;

    @BeforeEach
    void setUp() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(false);
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);

        savedUser = mock(User.class);
        when(savedUser.getUserId()).thenReturn(84L);
        when(savedUser.getName()).thenReturn("Test Faculty");
        when(savedUser.getEmail()).thenReturn(EMAIL);
        when(savedUser.getRole()).thenReturn(Role.FACULTY);
        when(savedUser.getAccountStatus()).thenReturn(AccountStatus.PENDING);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
    }

    @Test
    void savesPendingUnverifiedAccountWithEncodedPasswordAndReturnsSafeResponse() {
        RegistrationRequest request = request(Role.FACULTY);

        RegistrationResponse response = registrationService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User userToSave = userCaptor.getValue();
        assertThat(userToSave.getName()).isEqualTo("Test Faculty");
        assertThat(userToSave.getEmail()).isEqualTo(EMAIL);
        assertThat(userToSave.getPasswordHash()).isEqualTo(HASH).isNotEqualTo(PASSWORD);
        assertThat(userToSave.getPhone()).isEqualTo("555-0100");
        assertThat(userToSave.getRole()).isEqualTo(Role.FACULTY);
        assertThat(userToSave.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
        assertThat(userToSave.getEmailVerifiedAt()).isNull();
        verify(passwordEncoder).encode(PASSWORD);

        assertThat(response).isEqualTo(new RegistrationResponse(
                84L, "Test Faculty", EMAIL, "FACULTY", "PENDING"));
        verify(emailVerificationService).sendVerificationEmail(savedUser);
        verify(accountNotificationPort).registrationCompleted(84L, "FACULTY", java.util.List.of());
    }

    @Test
    void registersStudentsWithPendingStatusAndVerificationEmail() {
        when(savedUser.getRole()).thenReturn(Role.STUDENT);
        RegistrationResponse response = registrationService.register(request(Role.STUDENT));

        assertThat(response.role()).isEqualTo("STUDENT");
        assertThat(response.accountStatus()).isEqualTo("PENDING");
        verify(passwordEncoder).encode(PASSWORD);
        verify(emailVerificationService).sendVerificationEmail(savedUser);
        verify(accountNotificationPort).registrationCompleted(84L, "STUDENT", java.util.List.of());
    }

    @Test
    void notifiesTheRegistrantAndActiveAdministratorsWithoutEmailingAdminPayloads() {
        when(userRepository.findActiveAdministratorIds()).thenReturn(java.util.List.of(7L));

        registrationService.register(request(Role.FACULTY));

        verify(accountNotificationPort).registrationCompleted(
                84L, "FACULTY", java.util.List.of(7L));
    }

    @Test
    void rejectsDuplicateEmailWithoutEncodingOrSaving() {
        when(userRepository.existsByEmail(EMAIL)).thenReturn(true);

        assertApiError(request(Role.STUDENT), HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED");

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void rejectsAdminRoleWithoutRepositoryOrPasswordOperations() {
        assertApiError(request(Role.ADMIN), HttpStatus.BAD_REQUEST, "ROLE_NOT_ALLOWED");

        verify(userRepository, never()).existsByEmail(any());
        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
        verify(emailVerificationService, never()).sendVerificationEmail(any());
    }

    @Test
    void reportsEmailDeliveryFailureInsteadOfReturningRegistrationSuccess() {
        doThrow(new MailSendException("SMTP unavailable"))
                .when(emailVerificationService).sendVerificationEmail(savedUser);

        assertApiError(request(Role.FACULTY), HttpStatus.SERVICE_UNAVAILABLE,
                "VERIFICATION_EMAIL_FAILED");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getAccountStatus()).isEqualTo(AccountStatus.PENDING);
        assertThat(userCaptor.getValue().getEmailVerifiedAt()).isNull();
        verify(emailVerificationService).sendVerificationEmail(savedUser);
        verify(accountNotificationPort, never()).registrationCompleted(anyLong(), any(), any());
    }

    @Test
    void resendUsesSamePublicResponsePathWithoutSendingForUnknownEmail() {
        registrationService.resendVerification(EMAIL);

        verify(userRepository).findByEmail(EMAIL);
        verify(emailVerificationService, never()).sendVerificationEmail(any());
    }

    @Test
    void resendsOnlyForUnverifiedPendingStudentOrFacultyAccounts() {
        when(savedUser.getEmailVerifiedAt()).thenReturn(null);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(savedUser));

        registrationService.resendVerification(EMAIL);

        verify(emailVerificationService).sendVerificationEmail(savedUser);
    }

    @Test
    void doesNotResendVerificationForVerifiedAccounts() {
        when(savedUser.getEmailVerifiedAt()).thenReturn(LocalDateTime.now());
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(savedUser));

        registrationService.resendVerification(EMAIL);

        verify(emailVerificationService, never()).sendVerificationEmail(any());
    }

    private RegistrationRequest request(Role role) {
        return new RegistrationRequest("Test Faculty", EMAIL, PASSWORD, "555-0100", role);
    }

    private void assertApiError(RegistrationRequest request, HttpStatus status, String code) {
        assertThatThrownBy(() -> registrationService.register(request))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(status);
                    assertThat(apiException.getCode()).isEqualTo(code);
                });
    }
}
