package com.campusconnect.academic.port.announcement;

import java.util.Optional;
import java.util.Set;

public interface AnnouncementAcademicDataPort {

    Optional<Integer> findFacultyDepartmentId(Long userId);

    boolean departmentsExist(Set<Integer> departmentIds);
}
