package com.campusconnect.academic.dto;

import com.campusconnect.academic.repository.DepartmentOptionProjection;

public record DepartmentOptionResponse(Integer departmentId, String code, String name) {

    public static DepartmentOptionResponse from(DepartmentOptionProjection department) {
        return new DepartmentOptionResponse(
                department.getDepartmentId(), department.getCode(), department.getName());
    }
}
