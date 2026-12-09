package com.campusconnect.academic.adapter;

import java.util.Set;

import com.campusconnect.academic.port.announcement.AnnouncementAcademicDataPort;
import com.campusconnect.academic.repository.DepartmentRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class AnnouncementAcademicDataAdapter implements AnnouncementAcademicDataPort {

    private final FacultyProfileRepository facultyProfileRepository;
    private final DepartmentRepository departmentRepository;

    public AnnouncementAcademicDataAdapter(
            FacultyProfileRepository facultyProfileRepository,
            DepartmentRepository departmentRepository) {
        this.facultyProfileRepository = facultyProfileRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public java.util.Optional<Integer> findFacultyDepartmentId(Long userId) {
        return facultyProfileRepository.findById(userId)
                .map(com.campusconnect.academic.entity.FacultyProfile::getDepartmentId);
    }

    @Override
    public boolean departmentsExist(Set<Integer> departmentIds) {
        return departmentRepository.findAllById(departmentIds).stream()
                .map(com.campusconnect.academic.entity.Department::getDepartmentId)
                .distinct()
                .count() == departmentIds.size();
    }
}
