package com.campusconnect.profile.repository;

import com.campusconnect.profile.entity.StudentProfilePicture;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentProfilePictureRepository
        extends JpaRepository<StudentProfilePicture, Long> {
}
