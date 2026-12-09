package com.campusconnect.meeting.repository;

import java.time.LocalDate;
import java.time.LocalTime;

public interface AvailabilitySlotProjection {

    Long getSlotId();
    Long getFacultyId();
    LocalDate getSlotDate();
    LocalTime getStartTime();
    LocalTime getEndTime();
    String getLocationNote();
    Number getActive();
    Number getBooked();
}
