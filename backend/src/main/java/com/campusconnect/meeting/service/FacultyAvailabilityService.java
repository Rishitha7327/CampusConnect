package com.campusconnect.meeting.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.meeting.dto.AvailabilitySlotRequest;
import com.campusconnect.meeting.dto.AvailabilitySlotResponse;
import com.campusconnect.meeting.dto.AvailabilityStatus;
import com.campusconnect.meeting.entity.FacultyAvailabilitySlot;
import com.campusconnect.meeting.repository.AvailabilitySlotProjection;
import com.campusconnect.meeting.repository.FacultyAvailabilityRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyAvailabilityService {

    private static final Logger log = LoggerFactory.getLogger(FacultyAvailabilityService.class);

    private final FacultyAvailabilityRepository repository;

    public FacultyAvailabilityService(FacultyAvailabilityRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlotResponse> listMyAvailability(
            Long facultyId, LocalDate fromDate, LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        requireFacultyProfile(facultyId);
        List<AvailabilitySlotProjection> slots = fromDate == null
                ? repository.findOwnedSlots(facultyId)
                : repository.findOwnedSlotsBetween(facultyId, fromDate, toDate);
        return slots.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AvailabilitySlotResponse createSlot(
            Long authenticatedFacultyId, AvailabilitySlotRequest request) {
        validateRequest(request);
        lockFacultyProfile(authenticatedFacultyId);
        ensureNoOverlap(
                authenticatedFacultyId,
                request.slotDate(),
                request.startTime(),
                request.endTime());

        FacultyAvailabilitySlot slot = new FacultyAvailabilitySlot(
                authenticatedFacultyId,
                request.slotDate(),
                request.startTime(),
                request.endTime(),
                normalizeLocationNote(request.locationNote()));
        return toResponse(repository.save(slot));
    }

    @Transactional
    public AvailabilitySlotResponse updateSlot(
            Long authenticatedFacultyId,
            Long slotId,
            AvailabilitySlotRequest request) {
        validateRequest(request);
        lockFacultyProfile(authenticatedFacultyId);
        FacultyAvailabilitySlot slot = findOwnedSlotForUpdate(slotId, authenticatedFacultyId);
        ensureNotBookedOrPending(slotId);
        ensureNoOverlap(
                authenticatedFacultyId,
                request.slotDate(),
                request.startTime(),
                request.endTime(),
                slotId);

        slot.updateDetails(
                request.slotDate(),
                request.startTime(),
                request.endTime(),
                normalizeLocationNote(request.locationNote()));
        return toResponse(repository.save(slot));
    }

    @Transactional
    public void deleteSlot(Long authenticatedFacultyId, Long slotId) {
        lockFacultyProfile(authenticatedFacultyId);
        FacultyAvailabilitySlot slot = findOwnedSlotForUpdate(slotId, authenticatedFacultyId);
        ensureNotBookedOrPending(slotId);
        if (repository.countMeetingRequests(slotId) > 0) {
            slot.deactivate();
            repository.save(slot);
            return;
        }
        repository.delete(slot);
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlotResponse> listFacultyAvailability(
            Long facultyId, LocalDate date) {
        if (date == null) {
            throw invalidRequest("A date is required to view faculty availability.");
        }
        if (date.isBefore(LocalDate.now())) {
            throw invalidRequest("Past dates cannot be used to view faculty availability.");
        }
        if (repository.countListedActiveFaculty(facultyId) == 0) {
            throw new ResourceNotFoundException(
                    "FACULTY_NOT_FOUND",
                    "The faculty member is not available in the directory.");
        }
        return repository.findListedFacultySlotsForDate(facultyId, date).stream()
                .map(this::toResponse)
                .toList();
    }

    private void requireFacultyProfile(Long facultyId) {
        if (repository.countActiveFacultyProfiles(facultyId) == 0) {
            log.warn(
                    "Faculty availability requested without a faculty profile; authenticated userId={}",
                    facultyId);
            throw new ResourceNotFoundException(
                    "FACULTY_PROFILE_NOT_FOUND",
                    "No faculty profile is configured for this account. Contact an administrator "
                            + "to complete faculty profile provisioning.");
        }
    }

    private void lockFacultyProfile(Long facultyId) {
        repository.lockFacultyProfile(facultyId).orElseThrow(() ->
                missingFacultyProfile(facultyId));
    }

    private ResourceNotFoundException missingFacultyProfile(Long facultyId) {
        log.warn(
                "Faculty availability change requested without a faculty profile; authenticated userId={}",
                facultyId);
        return new ResourceNotFoundException(
                "FACULTY_PROFILE_NOT_FOUND",
                "No faculty profile is configured for this account. Contact an administrator "
                        + "to complete faculty profile provisioning.");
    }

    private FacultyAvailabilitySlot findOwnedSlotForUpdate(Long slotId, Long facultyId) {
        return repository.findOwnedSlotForUpdate(slotId, facultyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AVAILABILITY_SLOT_NOT_FOUND",
                        "The availability slot was not found."));
    }

    private void validateRequest(AvailabilitySlotRequest request) {
        if (request == null) {
            throw invalidRequest("An availability slot is required.");
        }
        if (request.slotDate() == null || request.startTime() == null || request.endTime() == null) {
            throw invalidRequest("A date, start time, and end time are required.");
        }
        LocalDateTime now = LocalDateTime.now();
        if (request.slotDate().isBefore(now.toLocalDate())) {
            throw invalidRequest("Availability slots cannot be created or updated for past dates.");
        }
        if (LocalDateTime.of(request.slotDate(), request.startTime()).isBefore(now)) {
            throw invalidRequest("Availability slots must start in the future.");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw invalidRequest("The end time must be later than the start time.");
        }
        if (request.locationNote() != null && request.locationNote().length() > 255) {
            throw invalidRequest("The location note must be 255 characters or fewer.");
        }
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if ((fromDate == null) != (toDate == null)) {
            throw invalidRequest("Both availability date range boundaries are required.");
        }
        if (fromDate != null && toDate.isBefore(fromDate)) {
            throw invalidRequest("The end of the availability date range must not precede its start.");
        }
    }

    private void ensureNoOverlap(
            Long facultyId,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime) {
        if (repository.countOverlappingForCreate(facultyId, slotDate, startTime, endTime) > 0) {
            throw overlapConflict();
        }
    }

    private void ensureNoOverlap(
            Long facultyId,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            Long excludedSlotId) {
        if (repository.countOverlappingForUpdate(
                        facultyId, slotDate, startTime, endTime, excludedSlotId)
                > 0) {
            throw overlapConflict();
        }
    }

    private void ensureNotBookedOrPending(Long slotId) {
        if (repository.countBookedSlots(slotId) > 0
                || repository.countPendingRequests(slotId) > 0) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "AVAILABILITY_SLOT_IN_USE",
                    "This slot cannot be changed while it is booked or has a pending request.");
        }
    }

    private String normalizeLocationNote(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException overlapConflict() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "AVAILABILITY_SLOT_OVERLAP",
                "The availability slot overlaps another slot for this date.");
    }

    private ApiException invalidRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AVAILABILITY_SLOT", message);
    }

    private AvailabilitySlotResponse toResponse(AvailabilitySlotProjection slot) {
        boolean active = isSet(slot.getActive());
        boolean booked = isSet(slot.getBooked());
        return new AvailabilitySlotResponse(
                slot.getSlotId(),
                slot.getFacultyId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getLocationNote(),
                active,
                booked,
                status(active, booked));
    }

    private AvailabilitySlotResponse toResponse(FacultyAvailabilitySlot slot) {
        boolean active = slot.isActive();
        return new AvailabilitySlotResponse(
                slot.getSlotId(),
                slot.getFacultyId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getEndTime(),
                slot.getLocationNote(),
                active,
                false,
                status(active, false));
    }

    private AvailabilityStatus status(boolean active, boolean booked) {
        if (booked) {
            return AvailabilityStatus.BOOKED;
        }
        return active ? AvailabilityStatus.AVAILABLE : AvailabilityStatus.UNAVAILABLE;
    }

    private boolean isSet(Number value) {
        return value != null && value.intValue() != 0;
    }
}
