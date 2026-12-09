package com.campusconnect.auth.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final AuditPort auditPort;
    private final AccountNotificationPort accountNotificationPort;
    private final Clock clock;

    @Autowired
    public AdminUserService(
            UserRepository userRepository,
            AuditPort auditPort,
            AccountNotificationPort accountNotificationPort) {
        this(userRepository, auditPort, accountNotificationPort, Clock.systemUTC());
    }

    AdminUserService(
            UserRepository userRepository,
            AuditPort auditPort,
            AccountNotificationPort accountNotificationPort,
            Clock clock) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.accountNotificationPort = Objects.requireNonNull(
                accountNotificationPort, "accountNotificationPort must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Transactional(readOnly = true)
    public AdminUserPageResponse listUsers(
            int page, int size, Role role, AccountStatus accountStatus, String search) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        Page<User> result = userRepository.searchUsers(
                role,
                accountStatus,
                normalizedSearch,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        Page<AdminUserResponse> users = result.map(AdminUserResponse::from);
        return new AdminUserPageResponse(
                users.getContent(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long userId) {
        return AdminUserResponse.from(userRepository.findById(userId)
                .orElseThrow(() -> userNotFound(userId)));
    }

    @Transactional
    public AdminUserResponse approve(
            Long userId, Long actorId, String actorEmail, String actorRole, String reason) {
        return transition(
                userId, actorId, actorEmail, actorRole,
                AccountStatus.PENDING, AccountStatus.ACTIVE, "USER_APPROVED", reason, true);
    }

    @Transactional
    public AdminUserResponse reject(
            Long userId, Long actorId, String actorEmail, String actorRole, String reason) {
        return transition(
                userId, actorId, actorEmail, actorRole,
                AccountStatus.PENDING, AccountStatus.REJECTED, "USER_REJECTED", reason, false);
    }

    @Transactional
    public AdminUserResponse suspend(
            Long userId, Long actorId, String actorEmail, String actorRole, String reason) {
        return transition(
                userId, actorId, actorEmail, actorRole,
                AccountStatus.ACTIVE, AccountStatus.SUSPENDED, "USER_SUSPENDED", reason, false);
    }

    @Transactional
    public AdminUserResponse reactivate(
            Long userId, Long actorId, String actorEmail, String actorRole, String reason) {
        return transition(
                userId, actorId, actorEmail, actorRole,
                AccountStatus.SUSPENDED, AccountStatus.ACTIVE, "USER_REACTIVATED", reason, false);
    }

    private AdminUserResponse transition(
            Long userId,
            Long actorId,
            String actorEmail,
            String actorRole,
            AccountStatus expectedStatus,
            AccountStatus nextStatus,
            String action,
            String reason,
            boolean requireEmailVerification) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> userNotFound(userId));

        AccountStatus currentStatus = user.getAccountStatus();
        if (currentStatus != expectedStatus) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_ACCOUNT_STATUS_TRANSITION",
                    "The account status does not allow this operation.");
        }
        if (requireEmailVerification && user.getEmailVerifiedAt() == null) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "EMAIL_VERIFICATION_REQUIRED",
                    "The account must be email-verified before approval.");
        }

        Map<String, Object> oldValues = new LinkedHashMap<>();
        oldValues.put("accountStatus", currentStatus.name());
        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("accountStatus", nextStatus.name());

        user.setAccountStatus(nextStatus);
        user.setStatusReason(normalizeReason(reason));
        user.setStatusChangedAt(LocalDateTime.now(clock));
        user.setStatusChangedBy(actorId);
        User savedUser = userRepository.save(user);

        auditPort.record(new AuditEvent(
                actorId,
                actorEmail,
                actorRole,
                true,
                action,
                "USER",
                userId.toString(),
                oldValues,
                newValues,
                null,
                null));
        notifyStatusChange(savedUser, nextStatus, action);
        return AdminUserResponse.from(savedUser);
    }

    private void notifyStatusChange(User user, AccountStatus nextStatus, String action) {
        accountNotificationPort.accountStatusChanged(
                user.getUserId(), nextStatus.name(), action, user.getStatusChangedAt());
    }

    private ApiException userNotFound(Long userId) {
        return new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "User " + userId + " was not found.");
    }

    private String normalizeReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return null;
        }
        return reason.trim();
    }
}
