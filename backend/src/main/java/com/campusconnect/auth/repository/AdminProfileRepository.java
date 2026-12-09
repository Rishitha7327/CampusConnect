package com.campusconnect.auth.repository;

import com.campusconnect.auth.entity.AdminProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminProfileRepository extends JpaRepository<AdminProfile, Long> {

    boolean existsByAdministratorNumber(String administratorNumber);
}
