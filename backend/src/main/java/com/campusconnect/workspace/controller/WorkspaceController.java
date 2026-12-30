package com.campusconnect.workspace.controller;

import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.workspace.dto.AdminDashboardResponse;
import com.campusconnect.workspace.dto.ApplyOpportunityRequest;
import com.campusconnect.workspace.dto.ApplicationResponse;
import com.campusconnect.workspace.dto.MeetingDecisionRequest;
import com.campusconnect.workspace.dto.MeetingRequest;
import com.campusconnect.workspace.dto.MeetingRescheduleRequest;
import com.campusconnect.workspace.dto.MeetingResponse;
import com.campusconnect.workspace.dto.OpportunityPageResponse;
import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.dto.StudentDashboardResponse;
import com.campusconnect.workspace.service.WorkspaceService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
public class WorkspaceController {

    private final WorkspaceService service;

    public WorkspaceController(WorkspaceService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/admin/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AdminDashboardResponse> adminDashboard(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.adminDashboard(), requestId);
    }

    @GetMapping("/api/v1/student/dashboard")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<StudentDashboardResponse> studentDashboard(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.studentDashboard(authenticatedUserId(jwt)), requestId);
    }

    @GetMapping("/api/v1/student/opportunities")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<OpportunityResponse>> opportunities(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listOpportunities(authenticatedUserId(jwt)), requestId);
    }

    @GetMapping("/api/v1/student/opportunities/search")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<OpportunityPageResponse> searchOpportunities(
            @org.springframework.web.bind.annotation.RequestParam(required = false) String search,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String category,
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer departmentId,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String location,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String workMode,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String skill,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String paid,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "OPEN") String deadlineStatus,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "0") int page,
            @org.springframework.web.bind.annotation.RequestParam(defaultValue = "12") int size,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.searchOpportunities(
                authenticatedUserId(jwt),
                search, category, departmentId, location, workMode,
                skill, paid, deadlineStatus, page, size), requestId);
    }

    @PostMapping("/api/v1/student/opportunities/{opportunityId}/applications")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Void> apply(
            @PathVariable @Positive Long opportunityId,
            @Valid @RequestBody ApplyOpportunityRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        service.apply(
                authenticatedUserId(jwt),
                opportunityId,
                request.coverLetter(),
                Boolean.TRUE.equals(request.externalConfirmed()));
        return ApiResponse.of(null, requestId);
    }

    @GetMapping("/api/v1/student/applications")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<ApplicationResponse>> applications(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listApplications(authenticatedUserId(jwt)), requestId);
    }

    @GetMapping("/api/v1/student/meetings")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<List<MeetingResponse>> studentMeetings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listStudentMeetings(authenticatedUserId(jwt)), requestId);
    }

    @PostMapping("/api/v1/student/meetings/{meetingId}/cancel")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<MeetingResponse> cancelStudentMeeting(
            @PathVariable @Positive Long meetingId,
            @Valid @RequestBody(required = false) MeetingDecisionRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.cancelStudentMeeting(
                        authenticatedUserId(jwt),
                        meetingId,
                        request == null ? null : request.responseNote()),
                requestId);
    }

    @PostMapping("/api/v1/student/meetings/{meetingId}/reschedule")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<MeetingResponse> rescheduleStudentMeeting(
            @PathVariable @Positive Long meetingId,
            @Valid @RequestBody MeetingRescheduleRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.rescheduleStudentMeeting(authenticatedUserId(jwt), meetingId, request),
                requestId);
    }

    @PostMapping("/api/v1/student/meetings")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<MeetingResponse> requestMeeting(
            @Valid @RequestBody MeetingRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.requestMeeting(authenticatedUserId(jwt), request), requestId);
    }

    @GetMapping("/api/v1/faculty/meetings")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<List<MeetingResponse>> facultyMeetings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listFacultyMeetings(authenticatedUserId(jwt)), requestId);
    }

    @PostMapping("/api/v1/faculty/meetings/{meetingId}/accept")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<MeetingResponse> acceptMeeting(
            @PathVariable @Positive Long meetingId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.acceptMeeting(authenticatedUserId(jwt), meetingId), requestId);
    }

    @PostMapping("/api/v1/faculty/meetings/{meetingId}/reject")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<MeetingResponse> rejectMeeting(
            @PathVariable @Positive Long meetingId,
            @Valid @RequestBody(required = false) MeetingDecisionRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.rejectMeeting(
                authenticatedUserId(jwt), meetingId,
                request == null ? null : request.responseNote()), requestId);
    }

    @PostMapping("/api/v1/faculty/meetings/{meetingId}/cancel")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<MeetingResponse> cancelFacultyMeeting(
            @PathVariable @Positive Long meetingId,
            @Valid @RequestBody(required = false) MeetingDecisionRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.cancelFacultyMeeting(
                authenticatedUserId(jwt), meetingId,
                request == null ? null : request.responseNote()), requestId);
    }

    @PostMapping("/api/v1/faculty/meetings/{meetingId}/reschedule")
    @PreAuthorize("hasRole('FACULTY')")
    public ApiResponse<MeetingResponse> rescheduleFacultyMeeting(
            @PathVariable @Positive Long meetingId,
            @Valid @RequestBody MeetingRescheduleRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.rescheduleFacultyMeeting(authenticatedUserId(jwt), meetingId, request),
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
}
