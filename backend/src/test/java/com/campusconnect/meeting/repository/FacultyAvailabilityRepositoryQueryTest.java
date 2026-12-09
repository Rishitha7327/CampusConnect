package com.campusconnect.meeting.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

class FacultyAvailabilityRepositoryQueryTest {

    @Test
    void locksTheFacultyParentToSerializeAvailabilityWrites() throws NoSuchMethodException {
        Query query = query("lockFacultyProfile", Long.class);
        Query countQuery = query("countActiveFacultyProfiles", Long.class);

        assertThat(query.nativeQuery()).isTrue();
        assertThat(query.value())
                .contains("from faculty_profiles fp", "fp.user_id = :facultyId", "for update");
        assertThat(countQuery.value())
                .contains(
                        "select count(*)",
                        "from faculty_profiles fp",
                        "fp.user_id = :facultyId",
                        "fp.is_active = 1");
        assertThat(FacultyAvailabilityRepository.class
                        .getMethod("countActiveFacultyProfiles", Long.class)
                        .getReturnType())
                .isEqualTo(long.class);
    }

    @Test
    void nativeExistenceChecksUseNumericCountResults() throws NoSuchMethodException {
        assertCountQuery("countListedActiveFaculty", Long.class);
        assertCountQuery("countBookedSlots", Long.class);
        assertCountQuery("countPendingRequests", Long.class);
        assertCountQuery("countMeetingRequests", Long.class);
    }

    @Test
    void rejectsOverlappingRangesUsingStrictIntervalComparison() throws NoSuchMethodException {
        Query createQuery = query(
                "countOverlappingForCreate", Long.class, LocalDate.class, LocalTime.class, LocalTime.class);
        Query updateQuery = query(
                "countOverlappingForUpdate",
                Long.class, LocalDate.class, LocalTime.class, LocalTime.class, Long.class);

        assertThat(createQuery.value()).contains(
                "from faculty_availability_slots",
                "start_time < :endTime",
                "end_time > :startTime");
        assertThat(updateQuery.value()).contains(
                "start_time < :endTime",
                "end_time > :startTime",
                "slot_id <> :excludedSlotId");
    }

    @Test
    void readsBookingStatusAndOnlyPublicActiveFacultyForStudents() throws NoSuchMethodException {
        Query studentQuery = query("findListedFacultySlotsForDate", Long.class, LocalDate.class);

        assertThat(studentQuery.nativeQuery()).isTrue();
        assertThat(studentQuery.value()).contains(
                "from faculty_availability_slots s",
                "left join meeting_bookings",
                "ms.code in ('PENDING', 'APPROVED')",
                "account_statuses",
                "ast.code = 'ACTIVE'",
                "is_listed_in_directory = 1",
                "fp.is_active = 1",
                "s.slot_date = :slotDate");
        assertThat(studentQuery.value()).doesNotContain("student_id", "purpose", "details");
    }

    @Test
    void everyAvailabilityProjectionReturnsNumericFlags() throws NoSuchMethodException {
        assertNumericFlags("findOwnedSlots", Long.class);
        assertNumericFlags(
                "findOwnedSlotsBetween", Long.class, LocalDate.class, LocalDate.class);
        assertNumericFlags(
                "findListedFacultySlotsForDate", Long.class, LocalDate.class);

        assertThat(AvailabilitySlotProjection.class.getMethod("getActive").getReturnType())
                .isEqualTo(Number.class);
        assertThat(AvailabilitySlotProjection.class.getMethod("getBooked").getReturnType())
                .isEqualTo(Number.class);
    }

    @Test
    void locksUpdatesByBothSlotAndFacultyOwner() throws NoSuchMethodException {
        Method method = FacultyAvailabilityRepository.class.getMethod(
                "findOwnedSlotForUpdate", Long.class, Long.class);

        assertThat(method.getAnnotation(org.springframework.data.jpa.repository.Lock.class))
                .isNotNull();
        assertThat(method.getAnnotation(Query.class).value())
                .contains("slotId = :slotId", "facultyId = :facultyId");
    }

    private Query query(String methodName, Class<?>... parameterTypes) throws NoSuchMethodException {
        return FacultyAvailabilityRepository.class.getMethod(methodName, parameterTypes)
                .getAnnotation(Query.class);
    }

    private void assertCountQuery(String methodName, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Method method = FacultyAvailabilityRepository.class.getMethod(methodName, parameterTypes);
        Query query = method.getAnnotation(Query.class);

        assertThat(query.nativeQuery()).isTrue();
        assertThat(query.value()).contains("select count(*)");
        assertThat(method.getReturnType()).isEqualTo(long.class);
    }

    private void assertNumericFlags(String methodName, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Query query = query(methodName, parameterTypes);

        assertThat(query.value())
                .contains("cast(case when s.is_active = 1")
                .contains("s.start_time > current_time")
                .contains("cast(case when b.slot_id is not null or exists")
                .contains("cast(case when")
                .contains("as unsigned) as booked")
                .doesNotContain("then false else true");
    }
}
