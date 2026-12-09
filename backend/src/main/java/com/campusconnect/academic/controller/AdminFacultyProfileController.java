package com.campusconnect.academic.controller;

import java.util.List;

import com.campusconnect.academic.dto.DepartmentOptionResponse;
import com.campusconnect.academic.dto.FacultyProfileAdminPageResponse;
import com.campusconnect.academic.dto.FacultyProfileCandidatePageResponse;
import com.campusconnect.academic.dto.FacultyProfileRecordResponse;
import com.campusconnect.academic.dto.FacultyProfileStatusRequest;
import com.campusconnect.academic.dto.FacultyProfileUpsertRequest;
import com.campusconnect.academic.service.FacultyProfileService;
import com.campusconnect.academic.security.AdminOnly;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/faculty-profiles")
@AdminOnly
@Validated
public class AdminFacultyProfileController {

    private final FacultyProfileService service;

    public AdminFacultyProfileController(FacultyProfileService service) {
        this.service = service;
    }

    @GetMapping("/pending")
    public ApiResponse<FacultyProfileCandidatePageResponse> listPendingProfiles(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 255) String search,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listPendingProfiles(page, size, search), requestId);
    }

    @GetMapping
    public ApiResponse<FacultyProfileAdminPageResponse> listProfiles(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 255) String search,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listProfiles(page, size, search), requestId);
    }

    @GetMapping("/departments")
    public ApiResponse<List<DepartmentOptionResponse>> listDepartments(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listDepartments(), requestId);
    }

    @GetMapping("/{userId}")
    public ApiResponse<FacultyProfileRecordResponse> getProfile(
            @PathVariable @Positive Long userId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.getProfile(userId), requestId);
    }

    @PostMapping("/{userId}")
    public ApiResponse<FacultyProfileRecordResponse> createProfile(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody FacultyProfileUpsertRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.createProfile(
                        userId, request, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PutMapping("/{userId}")
    public ApiResponse<FacultyProfileRecordResponse> updateProfile(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody FacultyProfileUpsertRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateProfile(
                        userId, request, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PatchMapping("/{userId}/status")
    public ApiResponse<FacultyProfileRecordResponse> updateProfileStatus(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody FacultyProfileStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.setProfileActive(
                        userId, request.active(), actorId(jwt),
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
