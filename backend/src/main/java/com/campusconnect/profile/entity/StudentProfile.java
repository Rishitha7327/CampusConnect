package com.campusconnect.profile.entity;

import java.time.Instant;
import java.time.Year;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "student_profiles")
public class StudentProfile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Generated(event = EventType.INSERT)
    @Column(name = "role_id", nullable = false, insertable = false, updatable = false)
    private Byte roleId;

    @Column(name = "student_number", nullable = false, length = 30)
    private String studentNumber;

    @Column(name = "department_id", nullable = false)
    private Integer departmentId;

    @Column(name = "program_id", nullable = false)
    private Integer programId;

    @Column(name = "current_semester_no", nullable = false)
    private Byte currentSemesterNumber;

    @Column(name = "section_id")
    private Integer sectionId;

    @Convert(converter = YearAttributeConverter.class)
    @Column(name = "admission_year", nullable = false, columnDefinition = "YEAR")
    private Year admissionYear;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected StudentProfile() {
    }

    public StudentProfile(
            Long userId,
            String studentNumber,
            Integer departmentId,
            Integer programId,
            Integer currentSemesterNumber,
            Year admissionYear) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.studentNumber = Objects.requireNonNull(studentNumber, "studentNumber must not be null");
        this.departmentId = Objects.requireNonNull(departmentId, "departmentId must not be null");
        this.programId = Objects.requireNonNull(programId, "programId must not be null");
        this.currentSemesterNumber = Objects.requireNonNull(
                currentSemesterNumber, "currentSemesterNumber must not be null").byteValue();
        this.admissionYear = Objects.requireNonNull(admissionYear, "admissionYear must not be null");
    }

    public Long getUserId() { return userId; }
    public Byte getRoleId() { return roleId; }
    public String getStudentNumber() { return studentNumber; }
    public Integer getDepartmentId() { return departmentId; }
    public Integer getProgramId() { return programId; }
    public Byte getCurrentSemesterNumber() { return currentSemesterNumber; }
    public Integer getSectionId() { return sectionId; }
    public Year getAdmissionYear() { return admissionYear; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
