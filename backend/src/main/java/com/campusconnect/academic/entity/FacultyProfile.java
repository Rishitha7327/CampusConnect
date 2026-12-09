package com.campusconnect.academic.entity;

import java.time.LocalDate;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "faculty_profiles",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_faculty_profiles_number",
                columnNames = "faculty_number"))
public class FacultyProfile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "faculty_number", nullable = false, length = 30)
    private String facultyNumber;

    @Column(name = "department_id", nullable = false)
    private Integer departmentId;

    @Column(name = "cabin_id")
    private Integer cabinId;

    @Column(name = "designation", nullable = false, length = 100)
    private String designation;

    @Column(name = "qualification", length = 255)
    private String qualification;

    @Column(name = "research_interests", length = 500)
    private String researchInterests;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String biography;

    @Column(name = "professional_experience", columnDefinition = "TEXT")
    private String professionalExperience;

    @Column(name = "joined_on")
    private LocalDate joinedOn;

    @Column(name = "is_listed_in_directory", nullable = false)
    private boolean listedInDirectory = true;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    protected FacultyProfile() {
    }

    public FacultyProfile(
            Long userId,
            String facultyNumber,
            Integer departmentId,
            String designation,
            String qualification,
            String researchInterests,
            String biography,
            LocalDate joinedOn,
            boolean listedInDirectory) {
        this(
                userId,
                facultyNumber,
                departmentId,
                designation,
                qualification,
                researchInterests,
                biography,
                null,
                joinedOn,
                listedInDirectory);
    }

    public FacultyProfile(
            Long userId,
            String facultyNumber,
            Integer departmentId,
            String designation,
            String qualification,
            String researchInterests,
            String biography,
            String professionalExperience,
            LocalDate joinedOn,
            boolean listedInDirectory) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        updateDetails(
                facultyNumber,
                departmentId,
                designation,
                qualification,
                researchInterests,
                biography,
                professionalExperience,
                joinedOn,
                listedInDirectory);
    }

    public void updateDetails(
            String facultyNumber,
            Integer departmentId,
            String designation,
            String qualification,
            String researchInterests,
            String biography,
            LocalDate joinedOn,
            boolean listedInDirectory) {
        updateDetails(
                facultyNumber,
                departmentId,
                designation,
                qualification,
                researchInterests,
                biography,
                null,
                joinedOn,
                listedInDirectory);
    }

    public void updateDetails(
            String facultyNumber,
            Integer departmentId,
            String designation,
            String qualification,
            String researchInterests,
            String biography,
            String professionalExperience,
            LocalDate joinedOn,
            boolean listedInDirectory) {
        this.facultyNumber = Objects.requireNonNull(
                facultyNumber, "facultyNumber must not be null");
        this.departmentId = Objects.requireNonNull(
                departmentId, "departmentId must not be null");
        this.designation = Objects.requireNonNull(
                designation, "designation must not be null");
        this.qualification = qualification;
        this.researchInterests = researchInterests;
        this.biography = biography;
        this.professionalExperience = professionalExperience;
        this.joinedOn = joinedOn;
        this.listedInDirectory = listedInDirectory;
    }

    public Long getUserId() { return userId; }
    public String getFacultyNumber() { return facultyNumber; }
    public Integer getDepartmentId() { return departmentId; }
    public String getDesignation() { return designation; }
    public String getQualification() { return qualification; }
    public String getResearchInterests() { return researchInterests; }
    public String getBiography() { return biography; }
    public String getProfessionalExperience() { return professionalExperience; }
    public LocalDate getJoinedOn() { return joinedOn; }
    public boolean isListedInDirectory() { return listedInDirectory; }
    public Integer getCabinId() { return cabinId; }
    public boolean isActive() { return active; }
    public void assignCabin(Integer cabinId) { this.cabinId = cabinId; }
    public void setActive(boolean active) { this.active = active; }
}
