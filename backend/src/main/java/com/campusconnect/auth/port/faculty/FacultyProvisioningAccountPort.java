package com.campusconnect.auth.port.faculty;

import java.util.Optional;

public interface FacultyProvisioningAccountPort {

    Optional<FacultyProvisioningAccount> findForProvisioning(Long userId);

    void updatePhone(Long userId, String phone);
}
