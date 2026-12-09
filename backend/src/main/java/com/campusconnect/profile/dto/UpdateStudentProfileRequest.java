package com.campusconnect.profile.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateStudentProfileRequest(
        @NotBlank @Size(max = 150) String fullName,
        @Size(max = 20)
                @Pattern(regexp = "^[+()0-9 .-]*$", message = "Phone number contains invalid characters.")
                String phone,
        @PastOrPresent(message = "Date of birth cannot be in the future.")
        LocalDate dateOfBirth,
        @Size(max = 500) String address,
        @Size(max = 512) String profilePicture) {
}
