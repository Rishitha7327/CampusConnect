package com.campusconnect.workspace.controller;

import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.workspace.dto.ApplicationStatusUpdateRequest;
import com.campusconnect.workspace.dto.ManagedApplicationResponse;
import com.campusconnect.workspace.dto.OpportunityCreateRequest;
import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.dto.OpportunityStatusRequest;
import com.campusconnect.workspace.dto.OpportunitySyncSummaryResponse;
import com.campusconnect.workspace.dto.OpportunityTypeOptionResponse;
import com.campusconnect.workspace.service.InternshipSyncService;
import com.campusconnect.workspace.service.OpportunityManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/management/opportunities")
@PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
@Validated
public class OpportunityManagementController {

    private final OpportunityManagementService service;
    private final InternshipSyncService syncService;

    @Autowired
    public OpportunityManagementController(
            OpportunityManagementService service,
            InternshipSyncService syncService) {
        this.service = service;
        this.syncService = syncService;
    }

    public OpportunityManagementController(OpportunityManagementService service) {
        this(service, null);
    }

    @GetMapping("/types")
    public ApiResponse<List<OpportunityTypeOptionResponse>> listActiveTypes(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listActiveTypes(), requestId);
    }

    @GetMapping
    public ApiResponse<List<OpportunityResponse>> listManagedOpportunities(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listManagedOpportunities(actorId(jwt), actorRole(jwt)),
                requestId);
    }

    @PostMapping
    public ApiResponse<OpportunityResponse> createOpportunity(
            @Valid @RequestBody OpportunityCreateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.createOpportunity(
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        actorRole(jwt),
                        request),
                requestId);
    }

    @PutMapping("/{opportunityId}")
    public ApiResponse<OpportunityResponse> updateOpportunity(
            @PathVariable @Positive Long opportunityId,
            @Valid @RequestBody OpportunityCreateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateOpportunity(
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        actorRole(jwt),
                        opportunityId,
                        request),
                requestId);
    }

    @PatchMapping("/{opportunityId}/status")
    public ApiResponse<OpportunityResponse> updateOpportunityStatus(
            @PathVariable @Positive Long opportunityId,
            @Valid @RequestBody OpportunityStatusRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateOpportunityStatus(
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        actorRole(jwt),
                        opportunityId,
                        Boolean.TRUE.equals(request.active())),
                requestId);
    }

    @PostMapping("/sync")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<OpportunitySyncSummaryResponse> syncExternalInternships(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        if (syncService == null) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SYNC_UNAVAILABLE",
                    "Internship synchronization service is not configured.");
        }
        return ApiResponse.of(syncService.syncAllProviders(), requestId);
    }

    @GetMapping("/{opportunityId}/applications")
    public ApiResponse<List<ManagedApplicationResponse>> listApplications(
            @PathVariable @Positive Long opportunityId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listApplications(actorId(jwt), actorRole(jwt), opportunityId),
                requestId);
    }

    @PatchMapping("/{opportunityId}/applications/{applicationId}")
    public ApiResponse<ManagedApplicationResponse> updateApplicationStatus(
            @PathVariable @Positive Long opportunityId,
            @PathVariable @Positive Long applicationId,
            @Valid @RequestBody ApplicationStatusUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateApplicationStatus(
                        actorId(jwt),
                        jwt.getClaimAsString("email"),
                        actorRole(jwt),
                        opportunityId,
                        applicationId,
                        request),
                requestId);
    }

    private String actorRole(Jwt jwt) {
        return jwt.getClaimAsString("role");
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
