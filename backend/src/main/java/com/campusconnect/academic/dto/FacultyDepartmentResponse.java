package com.campusconnect.academic.dto;

import com.campusconnect.academic.repository.FacultyDepartmentProjection;

public record FacultyDepartmentResponse(Integer departmentId, String departmentName) {

    public static FacultyDepartmentResponse from(FacultyDepartmentProjection department) {
        return new FacultyDepartmentResponse(
                department.getDepartmentId(), department.getDepartmentName());
    }
}
