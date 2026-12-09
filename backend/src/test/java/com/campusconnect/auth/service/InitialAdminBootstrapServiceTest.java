package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.campusconnect.auth.entity.AdminProfile;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.AdminProfileRepository;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

class InitialAdminBootstrapServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-15T08:00:00Z");
    private static final String PASSWORD = "StrongPassword123";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final AdminProfileRepository adminProfileRepository = mock(AdminProfileRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final InitialAdminBootstrapService service = new InitialAdminBootstrapService(
            userRepository,
            adminProfileRepository,
            passwordEncoder,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(userRepository.lockAdminRoleForBootstrap()).thenReturn(List.of("ADMIN"));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "userId", 42L);
            return user;
        });
        when(adminProfileRepository.save(any(AdminProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsActiveVerifiedAdminAndCorrespondingProfileWithBcryptHash() throws NoSuchMethodException {
        char[] password = PASSWORD.toCharArray();

        AdminProfile profile = service.createInitialAdmin(
                "  Campus Admin  ",
                "  admin@campus.example  ",
                " ADM-0001 ",
                " System Administrator ",
                password);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User user = userCaptor.getValue();
        assertThat(user.getName()).isEqualTo("Campus Admin");
        assertThat(user.getEmail()).isEqualTo("admin@campus.example");
        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        assertThat(user.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(user.getEmailVerifiedAt()).isEqualTo(LocalDateTime.ofInstant(NOW, ZoneOffset.UTC));
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(user.getPasswordHash()).startsWith("$2a$");
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(password).containsOnly('\0');

        assertThat(profile.getUserId()).isEqualTo(42L);
        assertThat(profile.getAdministratorNumber()).isEqualTo("ADM-0001");
        assertThat(profile.getDesignation()).isEqualTo("System Administrator");
        verify(userRepository).lockAdminRoleForBootstrap();
        verify(userRepository).existsByRole(Role.ADMIN);
        verify(adminProfileRepository).save(any(AdminProfile.class));
        assertThat(InitialAdminBootstrapService.class
                .getMethod("createInitialAdmin", String.class, String.class, String.class,
                        String.class, char[].class)
                .getAnnotation(Transactional.class)).isNotNull();
    }

    @Test
    void refusesToCreateAnotherAdmin() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);
        char[] password = PASSWORD.toCharArray();

        assertThatThrownBy(() -> service.createInitialAdmin(
                "Campus Admin", "admin@campus.example", "ADM-0001", "Administrator", password))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("An ADMIN account already exists");

        assertThat(password).containsOnly('\0');
        verify(userRepository, never()).save(any(User.class));
        verify(adminProfileRepository, never()).save(any(AdminProfile.class));
    }

    @Test
    void rejectsInvalidDetailsAndWeakPasswordsBeforeDatabaseAccess() {
        assertInvalid(" ", "admin@campus.example", "ADM-0001", "Administrator", PASSWORD);
        assertInvalid("Campus Admin", "not-an-email", "ADM-0001", "Administrator", PASSWORD);
        assertInvalid("Campus Admin", "admin@campus.example", " ", "Administrator", PASSWORD);
        assertInvalid("Campus Admin", "admin@campus.example", "ADM-0001", " ", PASSWORD);
        assertInvalid("Campus Admin", "admin@campus.example", "ADM-0001", "Administrator", "short");

        verify(userRepository, never()).lockAdminRoleForBootstrap();
        verify(userRepository, never()).save(any(User.class));
        verify(adminProfileRepository, never()).save(any(AdminProfile.class));
    }

    private void assertInvalid(
            String name,
            String email,
            String administratorNumber,
            String designation,
            String password) {
        char[] passwordChars = password.toCharArray();
        assertThatThrownBy(() -> service.createInitialAdmin(
                name, email, administratorNumber, designation, passwordChars))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(passwordChars).containsOnly('\0');
    }
}
