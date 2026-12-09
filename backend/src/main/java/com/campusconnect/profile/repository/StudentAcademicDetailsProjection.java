package com.campusconnect.profile.repository;

public interface StudentAcademicDetailsProjection {

    String getStudentNumber();
    String getDepartmentName();
    String getDepartmentCode();
    String getProgramName();
    String getProgramCode();
    String getProgramLevel();
    Integer getCurrentSemesterNumber();
    String getSectionName();
    String getAdmissionYear();
    String getSemesterName();
    String getTermTypeName();
    String getAcademicYearLabel();
}
