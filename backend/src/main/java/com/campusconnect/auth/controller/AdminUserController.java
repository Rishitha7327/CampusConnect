package com.campusconnect.auth.controller;

import com.campusconnect.auth.dto.AdminUserPageResponse;
import com.campusconnect.auth.dto.AdminUserResponse;
import com.campusconnect.auth.dto.AdminUserStatusRequest;
import com.campusconnect.auth.service.AdminUserService;
import com.campusconnect.auth.security.authorization.AdminOnly;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@AdminOnly
@Validated
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ApiResponse<AdminUserPageResponse> listUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) AccountStatus accountStatus,
            @RequestParam(required = false) @Size(max = 255) String search,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                adminUserService.listUsers(page, size, role, accountStatus, search), requestId);
    }

    @GetMapping("/{userId}")
    public ApiResponse<AdminUserResponse> getUser(
            @PathVariable @Positive Long userId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(adminUserService.getUser(userId), requestId);
    }

    @PostMapping("/{userId}/approval")
    public ApiResponse<AdminUserResponse> approve(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody(required = false) AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                adminUserService.approve(
                        userId, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role"), reason(request)),
                requestId);
    }

    @PostMapping("/{userId}/rejection")
    public ApiResponse<AdminUserResponse> reject(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody(required = false) AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                adminUserService.reject(
                        userId, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role"), reason(request)),
                requestId);
    }

    @PostMapping("/{userId}/suspension")
    public ApiResponse<AdminUserResponse> suspend(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody(required = false) AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                adminUserService.suspend(
                        userId, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role"), reason(request)),
                requestId);
    }

    @PostMapping("/{userId}/reactivation")
    public ApiResponse<AdminUserResponse> reactivate(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody(required = false) AdminUserStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                adminUserService.reactivate(
                        userId, actorId(jwt), jwt.getClaimAsString("email"),
                        jwt.getClaimAsString("role"), reason(request)),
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

    private String reason(AdminUserStatusRequest request) {
        return request == null ? null : request.reason();
    }
}
