package com.campusconnect.auth.port.profile;

import java.time.LocalDate;

import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;

public record StudentAccountProfile(
        String fullName,
        String email,
        String phone,
        String profilePicture,
        LocalDate dateOfBirth,
        String address,
        Role role,
        AccountStatus accountStatus) {
}
