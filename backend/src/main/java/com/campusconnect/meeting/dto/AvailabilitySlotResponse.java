package com.campusconnect.meeting.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AvailabilitySlotResponse(
        Long slotId,
        Long facultyId,
        LocalDate slotDate,
        LocalTime startTime,
        LocalTime endTime,
        String locationNote,
        boolean active,
        boolean booked,
        AvailabilityStatus status) {
}
