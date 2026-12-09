package com.campusconnect.academic.dto;

import com.campusconnect.academic.entity.Department;

public record DepartmentAdminResponse(
        Integer departmentId,
        String code,
        String name,
        String description,
        boolean active) {

    public static DepartmentAdminResponse from(Department department) {
        return new DepartmentAdminResponse(
                department.getDepartmentId(),
                department.getCode(),
                department.getName(),
                department.getDescription(),
                department.isActive());
    }
}
