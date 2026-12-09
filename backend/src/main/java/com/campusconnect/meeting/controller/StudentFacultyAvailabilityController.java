package com.campusconnect.meeting.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.meeting.dto.AvailabilitySlotResponse;
import com.campusconnect.meeting.security.StudentOnly;
import com.campusconnect.meeting.service.FacultyAvailabilityService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/student/faculty/{facultyId}/availability")
@StudentOnly
@Validated
public class StudentFacultyAvailabilityController {

    private final FacultyAvailabilityService service;

    public StudentFacultyAvailabilityController(FacultyAvailabilityService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<AvailabilitySlotResponse>> listFacultyAvailability(
            @PathVariable @Positive Long facultyId,
            @RequestParam(required = false) String date,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        if (date == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AVAILABILITY_DATE",
                    "A valid date is required to view faculty availability.");
        }
        try {
            return ApiResponse.of(
                    service.listFacultyAvailability(facultyId, LocalDate.parse(date)), requestId);
        } catch (DateTimeParseException exception) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AVAILABILITY_DATE",
                    "The date must use YYYY-MM-DD format.");
        }
    }
}
