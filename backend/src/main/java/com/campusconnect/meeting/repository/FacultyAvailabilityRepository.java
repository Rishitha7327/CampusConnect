package com.campusconnect.meeting.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.campusconnect.meeting.entity.FacultyAvailabilitySlot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FacultyAvailabilityRepository
        extends JpaRepository<FacultyAvailabilitySlot, Long> {

    @Query(value = """
            select fp.user_id
            from faculty_profiles fp
            where fp.user_id = :facultyId
              and fp.is_active = 1
            for update
            """, nativeQuery = true)
    Optional<Long> lockFacultyProfile(@Param("facultyId") Long facultyId);

    @Query(value = """
            select count(*)
            from faculty_profiles fp
            where fp.user_id = :facultyId
              and fp.is_active = 1
            """, nativeQuery = true)
    long countActiveFacultyProfiles(@Param("facultyId") Long facultyId);

    @Query(value = """
            select count(*)
            from faculty_profiles fp
            join users u on u.user_id = fp.user_id
            join account_statuses ast
              on ast.account_status_id = u.account_status_id
            where fp.user_id = :facultyId
              and fp.is_listed_in_directory = 1
              and fp.is_active = 1
              and ast.code = 'ACTIVE'
            """, nativeQuery = true)
    long countListedActiveFaculty(@Param("facultyId") Long facultyId);

    @Query(value = """
            select
                s.slot_id as slotId,
                s.faculty_id as facultyId,
                s.slot_date as slotDate,
                s.start_time as startTime,
                s.end_time as endTime,
                s.location_note as locationNote,
                cast(case when s.is_active = 1
                               and (s.slot_date > current_date
                                    or (s.slot_date = current_date and s.start_time > current_time))
                          then 1 else 0 end as unsigned) as active,
                cast(case when b.slot_id is not null or exists (
                    select 1 from meeting_requests mr
                    join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                    where mr.slot_id = s.slot_id and ms.code in ('PENDING', 'APPROVED')
                ) then 1 else 0 end as unsigned) as booked
            from faculty_availability_slots s
            left join meeting_bookings b on b.slot_id = s.slot_id
            where s.faculty_id = :facultyId
            order by s.slot_date, s.start_time, s.slot_id
            """, nativeQuery = true)
    List<AvailabilitySlotProjection> findOwnedSlots(
            @Param("facultyId") Long facultyId);

    @Query(value = """
            select
                s.slot_id as slotId,
                s.faculty_id as facultyId,
                s.slot_date as slotDate,
                s.start_time as startTime,
                s.end_time as endTime,
                s.location_note as locationNote,
                cast(case when s.is_active = 1
                               and (s.slot_date > current_date
                                    or (s.slot_date = current_date and s.start_time > current_time))
                          then 1 else 0 end as unsigned) as active,
                cast(case when b.slot_id is not null or exists (
                    select 1 from meeting_requests mr
                    join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                    where mr.slot_id = s.slot_id and ms.code in ('PENDING', 'APPROVED')
                ) then 1 else 0 end as unsigned) as booked
            from faculty_availability_slots s
            left join meeting_bookings b on b.slot_id = s.slot_id
            where s.faculty_id = :facultyId
              and s.slot_date between :fromDate and :toDate
            order by s.slot_date, s.start_time, s.slot_id
            """, nativeQuery = true)
    List<AvailabilitySlotProjection> findOwnedSlotsBetween(
            @Param("facultyId") Long facultyId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query(value = """
            select
                s.slot_id as slotId,
                s.faculty_id as facultyId,
                s.slot_date as slotDate,
                s.start_time as startTime,
                s.end_time as endTime,
                s.location_note as locationNote,
                cast(case when s.is_active = 1
                               and (s.slot_date > current_date
                                    or (s.slot_date = current_date and s.start_time > current_time))
                          then 1 else 0 end as unsigned) as active,
                cast(case when b.slot_id is not null or exists (
                    select 1 from meeting_requests mr
                    join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                    where mr.slot_id = s.slot_id and ms.code in ('PENDING', 'APPROVED')
                ) then 1 else 0 end as unsigned) as booked
            from faculty_availability_slots s
            join faculty_profiles fp on fp.user_id = s.faculty_id
            join users u on u.user_id = fp.user_id
            join account_statuses ast
              on ast.account_status_id = u.account_status_id
            left join meeting_bookings b on b.slot_id = s.slot_id
            where s.faculty_id = :facultyId
              and s.slot_date = :slotDate
              and fp.is_listed_in_directory = 1
              and fp.is_active = 1
              and ast.code = 'ACTIVE'
            order by s.start_time, s.slot_id
            """, nativeQuery = true)
    List<AvailabilitySlotProjection> findListedFacultySlotsForDate(
            @Param("facultyId") Long facultyId,
            @Param("slotDate") LocalDate slotDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select slot from FacultyAvailabilitySlot slot "
            + "where slot.slotId = :slotId and slot.facultyId = :facultyId")
    Optional<FacultyAvailabilitySlot> findOwnedSlotForUpdate(
            @Param("slotId") Long slotId,
            @Param("facultyId") Long facultyId);

    @Query(value = """
            select count(*)
            from faculty_availability_slots s
            where s.faculty_id = :facultyId
              and s.slot_date = :slotDate
              and s.start_time < :endTime
              and s.end_time > :startTime
            """, nativeQuery = true)
    long countOverlappingForCreate(
            @Param("facultyId") Long facultyId,
            @Param("slotDate") LocalDate slotDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime);

    @Query(value = """
            select count(*)
            from faculty_availability_slots s
            where s.faculty_id = :facultyId
              and s.slot_date = :slotDate
              and s.slot_id <> :excludedSlotId
              and s.start_time < :endTime
              and s.end_time > :startTime
            """, nativeQuery = true)
    long countOverlappingForUpdate(
            @Param("facultyId") Long facultyId,
            @Param("slotDate") LocalDate slotDate,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime,
            @Param("excludedSlotId") Long excludedSlotId);

    @Query(value = """
            select count(*)
            from meeting_bookings b
            where b.slot_id = :slotId
            """, nativeQuery = true)
    long countBookedSlots(@Param("slotId") Long slotId);

    @Query(value = """
            select count(*)
            from meeting_requests mr
            join meeting_statuses ms
              on ms.meeting_status_id = mr.meeting_status_id
            where mr.slot_id = :slotId
              and ms.code = 'PENDING'
            """, nativeQuery = true)
    long countPendingRequests(@Param("slotId") Long slotId);

    @Query(value = """
            select count(*)
            from meeting_requests mr
            where mr.slot_id = :slotId
            """, nativeQuery = true)
    long countMeetingRequests(@Param("slotId") Long slotId);
}
