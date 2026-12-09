package com.campusconnect.academic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "v_faculty_directory")
public class FacultyDirectoryEntry {

    @Id
    @Column(name = "faculty_user_id", nullable = false, updatable = false)
    private Long facultyId;

    protected FacultyDirectoryEntry() {
    }

    public Long getFacultyId() { return facultyId; }
}
