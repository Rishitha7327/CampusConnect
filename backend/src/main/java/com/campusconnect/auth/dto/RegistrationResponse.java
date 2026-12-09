package com.campusconnect.auth.dto;

public record RegistrationResponse(
        Long userId,
        String name,
        String email,
        String role,
        String accountStatus) {
}
