package com.campusconnect.academic.controller;

import java.util.List;

import com.campusconnect.academic.dto.DepartmentAdminRequest;
import com.campusconnect.academic.dto.DepartmentAdminResponse;
import com.campusconnect.academic.dto.DepartmentStatusRequest;
import com.campusconnect.academic.security.AdminOnly;
import com.campusconnect.academic.service.DepartmentManagementService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/departments")
@AdminOnly
@Validated
public class AdminDepartmentController {

    private final DepartmentManagementService service;

    public AdminDepartmentController(DepartmentManagementService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<DepartmentAdminResponse>> listDepartments(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listDepartments(), requestId);
    }

    @PostMapping
    public ApiResponse<DepartmentAdminResponse> createDepartment(
            @Valid @RequestBody DepartmentAdminRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.createDepartment(
                        request, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PutMapping("/{departmentId}")
    public ApiResponse<DepartmentAdminResponse> updateDepartment(
            @PathVariable @Positive Integer departmentId,
            @Valid @RequestBody DepartmentAdminRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateDepartment(
                        departmentId, request, actorId(jwt),
                        jwt.getClaimAsString("email"), jwt.getClaimAsString("role")),
                requestId);
    }

    @PatchMapping("/{departmentId}/status")
    public ApiResponse<DepartmentAdminResponse> updateDepartmentStatus(
            @PathVariable @Positive Integer departmentId,
            @Valid @RequestBody DepartmentStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.setDepartmentActive(
                        departmentId, request.active(), actorId(jwt),
                        jwt.getClaimAsString("email"), jwt.getClaimAsString("role")),
                requestId);
    }

    private Long actorId(Jwt jwt) {
        try {
            long actorId = Long.parseLong(jwt.getSubject());
            if (actorId <= 0) {
                throw new NumberFormatException("subject must be positive");
            }
            return actorId;
        } catch (NumberFormatException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_AUTHENTICATED_USER",
                    "The authenticated user identifier is invalid.");
        }
    }
}
