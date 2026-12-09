package com.campusconnect.academic.repository;

import java.util.List;
import java.util.Optional;

import com.campusconnect.academic.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Integer> {

    List<Department> findAllByOrderByNameAscDepartmentIdAsc();

    Optional<Department> findByCodeIgnoreCase(String code);

    Optional<Department> findByNameIgnoreCase(String name);
}
