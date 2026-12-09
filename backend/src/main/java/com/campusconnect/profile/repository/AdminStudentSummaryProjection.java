package com.campusconnect.profile.repository;

import java.time.Instant;
import java.time.LocalDateTime;

public interface AdminStudentSummaryProjection {

    Long getUserId();
    String getFullName();
    String getEmail();
    String getPhone();
    String getAccountStatus();
    LocalDateTime getEmailVerifiedAt();
    Instant getRegisteredAt();
    String getStudentNumber();
    Integer getDepartmentId();
    String getDepartmentName();
    String getDepartmentCode();
    String getProgramName();
    Integer getCurrentSemesterNumber();
    String getSectionName();
    String getAdmissionYear();
}
