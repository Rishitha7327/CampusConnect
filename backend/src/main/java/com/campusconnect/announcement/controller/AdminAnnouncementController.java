package com.campusconnect.announcement.controller;

import com.campusconnect.announcement.dto.AnnouncementPageResponse;
import com.campusconnect.announcement.dto.AnnouncementResponse;
import com.campusconnect.announcement.dto.AnnouncementUpsertRequest;
import com.campusconnect.announcement.service.AnnouncementService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.reference.enums.AnnouncementStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/admin/announcements")
@PreAuthorize("hasRole('ADMIN')")
@Validated
public class AdminAnnouncementController {

    private final AnnouncementService service;

    public AdminAnnouncementController(AnnouncementService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<AnnouncementPageResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) AnnouncementStatus status,
            @RequestParam(required = false) @Size(max = 255) String search,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listForAdmin(page, size, status, search), requestId);
    }

    @PostMapping
    public ApiResponse<AnnouncementResponse> create(
            @Valid @RequestBody AnnouncementUpsertRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.create(
                        request,
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PutMapping("/{announcementId}")
    public ApiResponse<AnnouncementResponse> update(
            @PathVariable @Positive Long announcementId,
            @Valid @RequestBody AnnouncementUpsertRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.update(
                        announcementId,
                        request,
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PostMapping("/{announcementId}/publish")
    public ApiResponse<AnnouncementResponse> publish(
            @PathVariable @Positive Long announcementId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.publish(
                        announcementId,
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role")),
                requestId);
    }

    @PostMapping("/{announcementId}/archive")
    public ApiResponse<AnnouncementResponse> archive(
            @PathVariable @Positive Long announcementId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.archive(
                        announcementId,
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
