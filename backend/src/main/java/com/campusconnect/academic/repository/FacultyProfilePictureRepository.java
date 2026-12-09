package com.campusconnect.academic.repository;

import com.campusconnect.academic.entity.FacultyProfilePicture;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyProfilePictureRepository
        extends JpaRepository<FacultyProfilePicture, Long> {
}
