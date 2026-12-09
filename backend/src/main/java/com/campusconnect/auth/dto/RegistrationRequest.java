package com.campusconnect.auth.dto;

import com.campusconnect.reference.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 12) String password,
        @Size(max = 20) String phone,
        @NotNull Role requestedRole) {
}
