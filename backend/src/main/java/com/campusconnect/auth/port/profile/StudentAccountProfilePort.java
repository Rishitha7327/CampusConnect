package com.campusconnect.auth.port.profile;

import java.time.LocalDate;
import java.util.Optional;

public interface StudentAccountProfilePort {

    Optional<Long> lockStudentUserId(Long userId);

    Optional<StudentAccountProfile> findByUserId(Long userId);

    StudentAccountProfile updatePersonalDetails(
            Long userId,
            String fullName,
            String phone,
            LocalDate dateOfBirth,
            String address,
            String profilePicture);
}
