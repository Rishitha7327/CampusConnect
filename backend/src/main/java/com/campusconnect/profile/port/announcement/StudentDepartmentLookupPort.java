package com.campusconnect.profile.port.announcement;

import java.util.Optional;

public interface StudentDepartmentLookupPort {

    Optional<Integer> findStudentDepartmentId(Long userId);
}
