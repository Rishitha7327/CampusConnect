package com.campusconnect.profile.controller;

import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.profile.dto.AdminStudentDetailsResponse;
import com.campusconnect.profile.dto.AdminStudentPageResponse;
import com.campusconnect.profile.dto.AdminStudentUpdateRequest;
import com.campusconnect.profile.dto.StudentAcademicProgramOptionResponse;
import com.campusconnect.profile.dto.StudentAcademicProfileProvisionRequest;
import com.campusconnect.profile.service.AdminStudentService;
import com.campusconnect.reference.enums.AccountStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/students")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminStudentController {

    private final AdminStudentService service;

    public AdminStudentController(AdminStudentService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<AdminStudentPageResponse> listStudents(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) AccountStatus accountStatus,
            @RequestParam(required = false) @Positive Integer departmentId,
            @RequestParam(required = false) @Min(1901) @Max(2155) Integer admissionYear,
            @RequestParam(required = false) @Size(max = 255) String search,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listStudents(
                        page, size, accountStatus, departmentId, admissionYear, search),
                requestId);
    }

    @GetMapping("/academic-programs")
    public ApiResponse<List<StudentAcademicProgramOptionResponse>> listAcademicPrograms(
            @RequestParam @Positive Integer departmentId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listActiveProgramsByDepartment(departmentId),
                requestId);
    }

    @GetMapping("/{userId}")
    public ApiResponse<AdminStudentDetailsResponse> getStudent(
            @PathVariable @Positive Long userId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.getStudent(userId), requestId);
    }

    @PutMapping("/{userId}")
    public ApiResponse<AdminStudentDetailsResponse> updatePersonalDetails(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody AdminStudentUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updatePersonalDetails(
                        userId,
                        request,
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PostMapping("/{userId}/academic-profile")
    public ApiResponse<AdminStudentDetailsResponse> provisionAcademicProfile(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody StudentAcademicProfileProvisionRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.provisionAcademicProfile(
                        userId,
                        request,
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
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
