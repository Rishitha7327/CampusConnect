package com.campusconnect.announcement.controller;

import com.campusconnect.announcement.dto.AnnouncementPageResponse;
import com.campusconnect.announcement.service.AnnouncementService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.reference.enums.Role;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/announcements")
@PreAuthorize("hasAnyRole('STUDENT', 'FACULTY')")
@Validated
public class AnnouncementController {

    private final AnnouncementService service;

    public AnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<AnnouncementPageResponse> listVisible(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listVisible(authenticatedUserId(jwt), authenticatedRole(jwt), page, size),
                requestId);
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

    private Role authenticatedRole(Jwt jwt) {
        try {
            return Role.valueOf(jwt.getClaimAsString("role"));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_AUTHENTICATED_USER",
                    "The authenticated user role is invalid.");
        }
    }
}
