package com.campusconnect.meeting.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.meeting.dto.AvailabilitySlotRequest;
import com.campusconnect.meeting.dto.AvailabilitySlotResponse;
import com.campusconnect.meeting.security.FacultyOnly;
import com.campusconnect.meeting.service.FacultyAvailabilityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/faculty/availability")
@FacultyOnly
@Validated
public class FacultyAvailabilityController {

    private final FacultyAvailabilityService service;

    public FacultyAvailabilityController(FacultyAvailabilityService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AvailabilitySlotResponse>> listMyAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.listMyAvailability(
                        authenticatedFacultyId(jwt),
                        parseOptionalDate(from, "from"),
                        parseOptionalDate(to, "to")),
                requestId);
    }

    @PostMapping
    public ApiResponse<AvailabilitySlotResponse> createSlot(
            @Valid @RequestBody AvailabilitySlotRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.createSlot(authenticatedFacultyId(jwt), request), requestId);
    }

    @PutMapping("/{slotId}")
    public ApiResponse<AvailabilitySlotResponse> updateSlot(
            @PathVariable @Positive Long slotId,
            @Valid @RequestBody AvailabilitySlotRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.updateSlot(authenticatedFacultyId(jwt), slotId, request), requestId);
    }

    @DeleteMapping("/{slotId}")
    public ApiResponse<Void> deleteSlot(
            @PathVariable @Positive Long slotId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        service.deleteSlot(authenticatedFacultyId(jwt), slotId);
        return ApiResponse.<Void>of(null, requestId);
    }

    private Long authenticatedFacultyId(Jwt jwt) {
        try {
            long facultyId = Long.parseLong(jwt.getSubject());
            if (facultyId <= 0) {
                throw new NumberFormatException("subject must be positive");
            }
            return facultyId;
        } catch (NumberFormatException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_AUTHENTICATED_USER",
                    "The authenticated user identifier is invalid.");
        }
    }

    private LocalDate parseOptionalDate(String value, String parameterName) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AVAILABILITY_DATE",
                    "The " + parameterName + " date must use YYYY-MM-DD format.");
        }
    }
}
