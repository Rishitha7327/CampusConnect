package com.campusconnect.workspace.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record MeetingResponse(
        Long meetingId,
        Long slotId,
        Long facultyId,
        String facultyName,
        Long studentId,
        String studentName,
        LocalDate slotDate,
        LocalTime startTime,
        LocalTime endTime,
        String locationNote,
        String purpose,
        String details,
        String status,
        LocalDateTime requestedAt,
        LocalDateTime respondedAt,
        String responseNote) {
}
