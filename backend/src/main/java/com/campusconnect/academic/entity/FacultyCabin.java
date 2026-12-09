package com.campusconnect.academic.entity;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "faculty_cabins")
public class FacultyCabin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cabin_id", nullable = false, updatable = false)
    private Integer cabinId;

    @Column(name = "building", nullable = false, length = 100)
    private String building;

    @Column(name = "floor", nullable = false, length = 10)
    private String floor;

    @Column(name = "room_number", nullable = false, length = 30)
    private String roomNumber;

    @Column(name = "description", length = 255)
    private String description;

    protected FacultyCabin() {
    }

    public FacultyCabin(String building, String floor, String roomNumber, String description) {
        this.building = Objects.requireNonNull(building, "building must not be null");
        this.floor = Objects.requireNonNull(floor, "floor must not be null");
        this.roomNumber = Objects.requireNonNull(roomNumber, "roomNumber must not be null");
        this.description = description;
    }

    public Integer getCabinId() { return cabinId; }
    public String getBuilding() { return building; }
    public String getFloor() { return floor; }
    public String getRoomNumber() { return roomNumber; }
    public String getDescription() { return description; }
}
