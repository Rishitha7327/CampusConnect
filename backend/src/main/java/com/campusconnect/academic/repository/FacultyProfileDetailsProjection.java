package com.campusconnect.academic.repository;

import java.time.LocalDate;

public interface FacultyProfileDetailsProjection {

    Long getUserId();
    String getName();
    String getEmail();
    String getPhone();
    String getFacultyNumber();
    Integer getDepartmentId();
    String getDepartmentCode();
    String getDepartmentName();
    String getDesignation();
    String getQualification();
    String getResearchInterests();
    String getBiography();
    String getProfessionalExperience();
    String getProfilePicture();
    LocalDate getJoinedOn();
    Number getListedInDirectory();
    String getCabinBuilding();
    String getCabinFloor();
    String getCabinRoom();
    String getCabinDescription();
    Number getActive();
}
