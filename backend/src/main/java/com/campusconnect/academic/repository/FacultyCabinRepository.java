package com.campusconnect.academic.repository;

import java.util.Optional;

import com.campusconnect.academic.entity.FacultyCabin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FacultyCabinRepository extends JpaRepository<FacultyCabin, Integer> {

    Optional<FacultyCabin> findByBuildingAndFloorAndRoomNumber(
            String building, String floor, String roomNumber);
}
