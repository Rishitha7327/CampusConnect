package com.campusconnect.auth.port.notification;

import java.time.LocalDateTime;
import java.util.List;

public interface AccountNotificationPort {

    void registrationCompleted(long userId, String roleCode, List<Long> administratorIds);

    void emailVerified(long userId);

    void accountStatusChanged(long userId, String status, String action, LocalDateTime changedAt);
}
