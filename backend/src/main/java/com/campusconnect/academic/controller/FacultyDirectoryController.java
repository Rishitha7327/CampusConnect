package com.campusconnect.academic.controller;

import com.campusconnect.academic.dto.FacultyDirectoryPageResponse;
import com.campusconnect.academic.dto.FacultyProfilePictureContent;
import com.campusconnect.academic.dto.FacultyProfileResponse;
import com.campusconnect.academic.security.StudentOnly;
import com.campusconnect.academic.service.FacultyDirectoryService;
import com.campusconnect.academic.service.FacultyProfilePictureService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/faculty")
@StudentOnly
@Validated
public class FacultyDirectoryController {

    private final FacultyDirectoryService facultyDirectoryService;
    private final FacultyProfilePictureService pictureService;

    public FacultyDirectoryController(
            FacultyDirectoryService facultyDirectoryService,
            FacultyProfilePictureService pictureService) {
        this.facultyDirectoryService = facultyDirectoryService;
        this.pictureService = pictureService;
    }

    @GetMapping
    public ApiResponse<FacultyDirectoryPageResponse> listFaculty(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Size(max = 150) String search,
            @RequestParam(required = false) @Positive Integer departmentId,
            @RequestParam(required = false) @Size(max = 100) String designation,
            @RequestParam(required = false) Boolean hasCabin,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                facultyDirectoryService.listFaculty(
                        page, size, search, departmentId, designation, hasCabin), requestId);
    }

    @GetMapping("/{facultyId}")
    public ApiResponse<FacultyProfileResponse> getFacultyProfile(
            @PathVariable @Positive Long facultyId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(facultyDirectoryService.getFacultyProfile(facultyId), requestId);
    }

    @GetMapping("/{facultyId}/picture")
    public ResponseEntity<byte[]> getFacultyProfilePicture(
            @PathVariable @Positive Long facultyId) {
        FacultyProfilePictureContent picture = pictureService.getListedPicture(facultyId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(picture.mediaType()))
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .body(picture.imageData());
    }
}
