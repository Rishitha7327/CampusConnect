package com.campusconnect.auth.entity;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(
        name = "admin_profiles",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_admin_profiles_number",
                columnNames = "administrator_number"))
public class AdminProfile {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Generated(event = EventType.INSERT)
    @Column(name = "role_id", nullable = false, insertable = false, updatable = false)
    private Byte roleId;

    @Column(name = "administrator_number", nullable = false, length = 30)
    private String administratorNumber;

    @Column(name = "designation", nullable = false, length = 100)
    private String designation;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected AdminProfile() {
    }

    public AdminProfile(Long userId, String administratorNumber, String designation) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.administratorNumber = Objects.requireNonNull(
                administratorNumber, "administratorNumber must not be null");
        this.designation = Objects.requireNonNull(designation, "designation must not be null");
    }

    public Long getUserId() { return userId; }
    public Byte getRoleId() { return roleId; }
    public String getAdministratorNumber() { return administratorNumber; }
    public String getDesignation() { return designation; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
