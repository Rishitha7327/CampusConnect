package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Optional;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.port.profile.StudentAccountProfile;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class StudentAccountProfileAdapterTest {

    private final UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
    private final StudentAccountProfileAdapter adapter =
            new StudentAccountProfileAdapter(userRepository);

    @Test
    void locksOnlyAnExistingStudentAccountForAcademicProfileProvisioning() {
        when(userRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(studentUser()));

        assertThat(adapter.lockStudentUserId(42L)).contains(42L);
        verify(userRepository).findByIdForUpdate(42L);
    }

    @Test
    void doesNotAllowAcademicProvisioningForAnotherRole() {
        User faculty = new User(
                "Faculty Member", "faculty@example.test", "hash", Role.FACULTY, AccountStatus.ACTIVE);
        when(userRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(faculty));

        assertThat(adapter.lockStudentUserId(42L)).isEmpty();
    }

    @Test
    void returnsOnlySafeAccountProfileFields() {
        when(userRepository.findById(42L)).thenReturn(Optional.of(studentUser()));

        Optional<StudentAccountProfile> profile = adapter.findByUserId(42L);

        assertThat(profile).isPresent();
        assertThat(profile.orElseThrow()).isEqualTo(new StudentAccountProfile(
                "Alex Student",
                "alex@example.test",
                "555-0101",
                "/images/alex.png",
                null,
                null,
                Role.STUDENT,
                AccountStatus.ACTIVE));
    }

    @Test
    void updatesOnlyPersonalFieldsAndPreservesSensitiveAccountState() {
        User user = studentUser();
        LocalDateTime verifiedAt = LocalDateTime.parse("2026-01-02T03:04:05");
        user.setEmailVerifiedAt(verifiedAt);
        LocalDate dateOfBirth = LocalDate.of(2004, 5, 6);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentAccountProfile profile = adapter.updatePersonalDetails(
                42L,
                "Alex Updated",
                "555-0199",
                dateOfBirth,
                "12 Campus Road",
                "/images/updated.png");

        assertThat(profile.fullName()).isEqualTo("Alex Updated");
        assertThat(profile.phone()).isEqualTo("555-0199");
        assertThat(profile.profilePicture()).isEqualTo("/images/updated.png");
        assertThat(profile.dateOfBirth()).isEqualTo(dateOfBirth);
        assertThat(profile.address()).isEqualTo("12 Campus Road");
        assertThat(user.getEmail()).isEqualTo("alex@example.test");
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(user.getEmailVerifiedAt()).isEqualTo(verifiedAt);
        verify(userRepository).save(user);
    }

    @Test
    void refusesToUpdateNonStudentAccount() {
        User faculty = new User(
                "Faculty Member", "faculty@example.test", "hash", Role.FACULTY, AccountStatus.ACTIVE);
        when(userRepository.findById(42L)).thenReturn(Optional.of(faculty));

        assertThatThrownBy(() ->
                adapter.updatePersonalDetails(42L, "Changed", null, null, null, null))
                .isInstanceOf(ApiException.class)
                .satisfies(error ->
                        assertThat(((ApiException) error).getCode())
                                .isEqualTo("STUDENT_PROFILE_FORBIDDEN"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void reportsMissingAccountDuringUpdate() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                adapter.updatePersonalDetails(42L, "Changed", null, null, null, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("The authenticated user was not found.");
    }

    private User studentUser() {
        User user = new User(
                "Alex Student", "alex@example.test", "$2a$12$test-hash",
                Role.STUDENT, AccountStatus.ACTIVE);
        user.setPhone("555-0101");
        user.setProfilePicture("/images/alex.png");
        ReflectionTestUtils.setField(user, "userId", 42L);
        return user;
    }
}
