package com.campusconnect.academic.repository;

public interface FacultyDirectoryProjection {

    Long getFacultyId();
    String getName();
    String getEmail();
    String getFacultyNumber();
    String getProfilePicture();
    String getDesignation();
    Integer getDepartmentId();
    String getDepartmentName();
    String getQualification();
    String getResearchInterests();
    String getBiography();
    String getProfessionalExperience();
    Number getCabinAssigned();
    String getCabinBuilding();
    String getCabinFloor();
    String getCabinRoom();
    String getCabinDescription();
}
