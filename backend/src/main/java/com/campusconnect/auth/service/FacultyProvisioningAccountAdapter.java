package com.campusconnect.auth.service;

import java.util.Objects;
import java.util.Optional;

import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccount;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccountPort;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyProvisioningAccountAdapter implements FacultyProvisioningAccountPort {

    private final UserRepository userRepository;

    public FacultyProvisioningAccountAdapter(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(
                userRepository, "userRepository must not be null");
    }

    @Override
    @Transactional
    public Optional<FacultyProvisioningAccount> findForProvisioning(Long userId) {
        return userRepository.findByIdForUpdate(userId).map(FacultyProvisioningAccountAdapter::toAccount);
    }

    @Override
    @Transactional
    public void updatePhone(Long userId, String phone) {
        userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "The selected user was not found."))
                .setPhone(phone);
    }

    private static FacultyProvisioningAccount toAccount(User user) {
        return new FacultyProvisioningAccount(
                user.getUserId(),
                user.getRole(),
                user.getAccountStatus(),
                user.getEmailVerifiedAt() != null);
    }
}
