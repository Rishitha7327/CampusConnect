package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import com.campusconnect.auth.dto.AdminUserPageResponse;
import com.campusconnect.auth.dto.AdminUserResponse;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.port.notification.AccountNotificationPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

class AdminUserServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-03-04T05:06:07Z");
    private static final LocalDateTime FIXED_TIME =
            LocalDateTime.ofInstant(FIXED_INSTANT, ZoneOffset.UTC);

    private final UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
    private final AuditPort auditPort = org.mockito.Mockito.mock(AuditPort.class);
    private final AccountNotificationPort accountNotificationPort =
            org.mockito.Mockito.mock(AccountNotificationPort.class);
    private final AdminUserService service = new AdminUserService(
            userRepository,
            auditPort,
            accountNotificationPort,
            Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void springUsesAutowiredConstructorWhenCreatingServiceBean() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getBeanFactory().registerSingleton("userRepository", userRepository);
            context.getBeanFactory().registerSingleton("auditPort", auditPort);
            context.getBeanFactory().registerSingleton("accountNotificationPort", accountNotificationPort);
            context.register(AdminUserService.class);
            context.refresh();

            assertThat(context.getBean(AdminUserService.class)).isNotNull();
        }
    }

    @Test
    void listsUsersWithFiltersAndSafePageMetadata() {
        User user = user(41L, AccountStatus.PENDING, true);
        when(userRepository.searchUsers(
                eq(Role.STUDENT), eq(AccountStatus.PENDING), eq("Alex"), any()))
                .thenReturn(new PageImpl<>(
                        List.of(user), PageRequest.of(1, 10), 21));

        AdminUserPageResponse response =
                service.listUsers(1, 10, Role.STUDENT, AccountStatus.PENDING, "  Alex  ");

        assertThat(response.users()).containsExactly(AdminUserResponse.from(user));
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(21);
        assertThat(response.totalPages()).isEqualTo(3);
        verify(userRepository).searchUsers(
                eq(Role.STUDENT), eq(AccountStatus.PENDING), eq("Alex"), any());
    }

    @Test
    void returnsSafeUserDetailsWithoutPasswordHash() {
        User user = user(41L, AccountStatus.ACTIVE, true);
        when(userRepository.findById(41L)).thenReturn(Optional.of(user));

        AdminUserResponse response = service.getUser(41L);

        assertThat(response.userId()).isEqualTo(41L);
        assertThat(response.name()).isEqualTo("Alex Student");
        assertThat(response.role()).isEqualTo("STUDENT");
        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        assertThat(AdminUserResponse.class.getRecordComponents())
                .noneMatch(component -> component.getName().equals("passwordHash"));
    }

    @Test
    void approvesVerifiedPendingAccountAndAppendsStatusAuditEvent() {
        User user = user(41L, AccountStatus.PENDING, true);
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(user));

        AdminUserResponse response =
                service.approve(41L, 7L, "admin@example.test", "ADMIN", "Reviewed");

        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        assertThat(user.getStatusChangedAt()).isEqualTo(FIXED_TIME);
        assertThat(user.getStatusChangedBy()).isEqualTo(7L);
        assertThat(user.getStatusReason()).isEqualTo("Reviewed");
        ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPort).record(eventCaptor.capture());
        AuditEvent event = eventCaptor.getValue();
        assertThat(event.actorUserId()).isEqualTo(7L);
        assertThat(event.actorRoleCode()).isEqualTo("ADMIN");
        assertThat(event.adminAction()).isTrue();
        assertThat(event.action()).isEqualTo("USER_APPROVED");
        assertThat(event.entityType()).isEqualTo("USER");
        assertThat(event.entityId()).isEqualTo("41");
        assertThat(event.oldValues()).containsEntry("accountStatus", "PENDING");
        assertThat(event.newValues()).containsEntry("accountStatus", "ACTIVE");
        verify(accountNotificationPort).accountStatusChanged(
                41L, "ACTIVE", "USER_APPROVED", FIXED_TIME);
    }

    @Test
    void rejectsPendingAccount() {
        User user = user(41L, AccountStatus.PENDING, false);
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(user));

        AdminUserResponse response =
                service.reject(41L, 7L, "admin@example.test", "ADMIN", "Not eligible");

        assertThat(response.accountStatus()).isEqualTo("REJECTED");
        assertThat(user.getStatusReason()).isEqualTo("Not eligible");
        verify(auditPort).record(any(AuditEvent.class));
        verify(accountNotificationPort).accountStatusChanged(
                41L, "REJECTED", "USER_REJECTED", FIXED_TIME);
    }

    @Test
    void suspendsActiveAccount() {
        User user = user(41L, AccountStatus.ACTIVE, true);
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(user));

        AdminUserResponse response =
                service.suspend(41L, 7L, "admin@example.test", "ADMIN", "Policy review");

        assertThat(response.accountStatus()).isEqualTo("SUSPENDED");
        verify(auditPort).record(any(AuditEvent.class));
    }

    @Test
    void reactivatesSuspendedAccount() {
        User user = user(41L, AccountStatus.SUSPENDED, true);
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(user));

        AdminUserResponse response =
                service.reactivate(41L, 7L, "admin@example.test", "ADMIN", null);

        assertThat(response.accountStatus()).isEqualTo("ACTIVE");
        verify(auditPort).record(any(AuditEvent.class));
    }

    @Test
    void refusesToApproveUnverifiedAccount() {
        User user = user(41L, AccountStatus.PENDING, false);
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.of(user));

        assertApiError(() -> service.approve(41L, 7L, "admin@example.test", "ADMIN", null),
                "EMAIL_VERIFICATION_REQUIRED");

        verify(userRepository, never()).save(any(User.class));
        verify(auditPort, never()).record(any(AuditEvent.class));
        verify(accountNotificationPort, never()).accountStatusChanged(anyLong(), any(), any(), any());
    }

    @Test
    void rejectsInvalidStatusTransitionsWithoutSavingOrAuditing() {
        assertInvalidTransition(AccountStatus.ACTIVE, () ->
                service.approve(41L, 7L, "admin@example.test", "ADMIN", null));
        assertInvalidTransition(AccountStatus.ACTIVE, () ->
                service.reject(41L, 7L, "admin@example.test", "ADMIN", null));
        assertInvalidTransition(AccountStatus.PENDING, () ->
                service.suspend(41L, 7L, "admin@example.test", "ADMIN", null));
        assertInvalidTransition(AccountStatus.ACTIVE, () ->
                service.reactivate(41L, 7L, "admin@example.test", "ADMIN", null));
    }

    @Test
    void reportsMissingUser() {
        when(userRepository.findByIdForUpdate(41L)).thenReturn(Optional.empty());

        assertApiError(() -> service.reject(41L, 7L, "admin@example.test", "ADMIN", null),
                "USER_NOT_FOUND");
        verify(auditPort, never()).record(any(AuditEvent.class));
    }

    private void assertInvalidTransition(AccountStatus currentStatus, Runnable operation) {
        when(userRepository.findByIdForUpdate(41L))
                .thenReturn(Optional.of(user(41L, currentStatus, true)));

        assertApiError(operation, "INVALID_ACCOUNT_STATUS_TRANSITION");

        verify(userRepository, never()).save(any(User.class));
        verify(auditPort, never()).record(any(AuditEvent.class));
    }

    private void assertApiError(Runnable operation, String code) {
        assertThatThrownBy(() -> operation.run())
                .isInstanceOf(ApiException.class)
                .satisfies(exception ->
                        assertThat(((ApiException) exception).getCode()).isEqualTo(code));
    }

    private User user(Long userId, AccountStatus status, boolean verified) {
        User user = new User(
                "Alex Student",
                "alex@example.test",
                "$2a$12$test-password-hash",
                Role.STUDENT,
                status);
        ReflectionTestUtils.setField(user, "userId", userId);
        if (verified) {
            user.setEmailVerifiedAt(FIXED_TIME);
        }
        return user;
    }
}
