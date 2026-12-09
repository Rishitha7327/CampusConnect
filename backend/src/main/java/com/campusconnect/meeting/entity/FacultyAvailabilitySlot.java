package com.campusconnect.meeting.entity;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "faculty_availability_slots")
public class FacultyAvailabilitySlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "slot_id", nullable = false, updatable = false)
    private Long slotId;

    @Column(name = "faculty_id", nullable = false, updatable = false)
    private Long facultyId;

    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "location_note", length = 255)
    private String locationNote;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected FacultyAvailabilitySlot() {
    }

    public FacultyAvailabilitySlot(
            Long facultyId,
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String locationNote) {
        this.facultyId = Objects.requireNonNull(facultyId, "facultyId must not be null");
        updateDetails(slotDate, startTime, endTime, locationNote);
    }

    public void updateDetails(
            LocalDate slotDate,
            LocalTime startTime,
            LocalTime endTime,
            String locationNote) {
        this.slotDate = Objects.requireNonNull(slotDate, "slotDate must not be null");
        this.startTime = Objects.requireNonNull(startTime, "startTime must not be null");
        this.endTime = Objects.requireNonNull(endTime, "endTime must not be null");
        this.locationNote = locationNote;
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getSlotId() { return slotId; }
    public Long getFacultyId() { return facultyId; }
    public LocalDate getSlotDate() { return slotDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getLocationNote() { return locationNote; }
    public boolean isActive() { return active; }
}
