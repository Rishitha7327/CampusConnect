package com.campusconnect.academic.controller;

import java.util.List;

import com.campusconnect.academic.dto.DepartmentOptionResponse;
import com.campusconnect.academic.dto.FacultyProfilePictureContent;
import com.campusconnect.academic.dto.FacultyProfileRecordResponse;
import com.campusconnect.academic.dto.FacultyProfessionalProfileRequest;
import com.campusconnect.academic.security.FacultyOnly;
import com.campusconnect.academic.service.FacultyProfilePictureService;
import com.campusconnect.academic.service.FacultyProfileService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/faculty/profile")
@FacultyOnly
public class FacultyProfileController {

    private final FacultyProfileService service;
    private final FacultyProfilePictureService pictureService;

    public FacultyProfileController(
            FacultyProfileService service,
            FacultyProfilePictureService pictureService) {
        this.service = service;
        this.pictureService = pictureService;
    }

    @GetMapping
    public ApiResponse<FacultyProfileRecordResponse> getMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.getProfile(authenticatedUserId(jwt)), requestId);
    }

    @PutMapping
    public ApiResponse<FacultyProfileRecordResponse> updateMyProfile(
            @Valid @RequestBody FacultyProfessionalProfileRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateOwnProfessionalProfile(authenticatedUserId(jwt), request), requestId);
    }

    @GetMapping("/departments")
    public ApiResponse<List<DepartmentOptionResponse>> listDepartments(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listDepartments(), requestId);
    }

    @PostMapping(path = "/picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<FacultyProfileRecordResponse> uploadProfilePicture(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long userId = authenticatedUserId(jwt);
        pictureService.uploadOwnPicture(userId, file);
        return ApiResponse.of(service.getProfile(userId), requestId);
    }

    @GetMapping("/picture")
    public ResponseEntity<byte[]> getProfilePicture(@AuthenticationPrincipal Jwt jwt) {
        FacultyProfilePictureContent picture =
                pictureService.getOwnPicture(authenticatedUserId(jwt));
        return pictureResponse(picture);
    }

    private ResponseEntity<byte[]> pictureResponse(FacultyProfilePictureContent picture) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(picture.mediaType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(picture.imageData());
    }

    private Long authenticatedUserId(Jwt jwt) {
        try {
            long userId = Long.parseLong(jwt.getSubject());
            if (userId <= 0) {
                throw new NumberFormatException("subject must be positive");
            }
            return userId;
        } catch (NumberFormatException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_AUTHENTICATED_USER",
                    "The authenticated user identifier is invalid.");
        }
    }
}
