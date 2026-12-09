package com.campusconnect.profile.adapter;

import java.util.Optional;

import com.campusconnect.profile.port.announcement.StudentDepartmentLookupPort;
import com.campusconnect.profile.repository.StudentProfileRepository;
import org.springframework.stereotype.Component;

@Component
public class StudentDepartmentLookupAdapter implements StudentDepartmentLookupPort {

    private final StudentProfileRepository studentProfileRepository;

    public StudentDepartmentLookupAdapter(StudentProfileRepository studentProfileRepository) {
        this.studentProfileRepository = studentProfileRepository;
    }

    @Override
    public Optional<Integer> findStudentDepartmentId(Long userId) {
        return studentProfileRepository.findById(userId)
                .map(com.campusconnect.profile.entity.StudentProfile::getDepartmentId);
    }
}
