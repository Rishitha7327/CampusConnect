package com.campusconnect.auth.port.faculty;

import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;

public record FacultyProvisioningAccount(
        Long userId,
        Role role,
        AccountStatus accountStatus,
        boolean emailVerified) {
}
