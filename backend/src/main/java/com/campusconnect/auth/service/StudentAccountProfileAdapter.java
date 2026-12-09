package com.campusconnect.auth.service;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.port.profile.StudentAccountProfile;
import com.campusconnect.auth.port.profile.StudentAccountProfilePort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.reference.enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentAccountProfileAdapter implements StudentAccountProfilePort {

    private final UserRepository userRepository;

    public StudentAccountProfileAdapter(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
    }

    @Override
    @Transactional
    public Optional<Long> lockStudentUserId(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .filter(user -> user.getRole() == Role.STUDENT)
                .map(User::getUserId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StudentAccountProfile> findByUserId(Long userId) {
        return userRepository.findById(userId).map(StudentAccountProfileAdapter::toProfile);
    }

    @Override
    @Transactional
    public StudentAccountProfile updatePersonalDetails(
            Long userId,
            String fullName,
            String phone,
            LocalDate dateOfBirth,
            String address,
            String profilePicture) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "USER_NOT_FOUND", "The authenticated user was not found."));
        requireStudent(user);
        user.setName(fullName);
        user.setPhone(phone);
        user.setDateOfBirth(dateOfBirth);
        user.setAddress(address);
        user.setProfilePicture(profilePicture);
        return toProfile(userRepository.save(user));
    }

    private static StudentAccountProfile toProfile(User user) {
        return new StudentAccountProfile(
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getProfilePicture(),
                user.getDateOfBirth(),
                user.getAddress(),
                user.getRole(),
                user.getAccountStatus());
    }

    private void requireStudent(User user) {
        if (user.getRole() != Role.STUDENT) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "STUDENT_PROFILE_FORBIDDEN",
                    "Only students can access a student profile.");
        }
    }
}
