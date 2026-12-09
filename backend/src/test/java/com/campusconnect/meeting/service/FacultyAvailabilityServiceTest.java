package com.campusconnect.meeting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.meeting.dto.AvailabilitySlotRequest;
import com.campusconnect.meeting.dto.AvailabilitySlotResponse;
import com.campusconnect.meeting.dto.AvailabilityStatus;
import com.campusconnect.meeting.entity.FacultyAvailabilitySlot;
import com.campusconnect.meeting.repository.AvailabilitySlotProjection;
import com.campusconnect.meeting.repository.FacultyAvailabilityRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.http.HttpStatus;

class FacultyAvailabilityServiceTest {

    private static final Long FACULTY_ID = 42L;
    private static final LocalDate SLOT_DATE = LocalDate.now().plusDays(1);
    private final FacultyAvailabilityRepository repository =
            org.mockito.Mockito.mock(FacultyAvailabilityRepository.class);
    private final FacultyAvailabilityService service =
            new FacultyAvailabilityService(repository);

    @Test
    void createsAvailabilityForAuthenticatedFaculty() {
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.countOverlappingForCreate(
                FACULTY_ID, SLOT_DATE, LocalTime.of(9, 0), LocalTime.of(10, 0)))
                .thenReturn(0L);
        when(repository.save(any(FacultyAvailabilitySlot.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AvailabilitySlotResponse response = service.createSlot(
                FACULTY_ID,
                new AvailabilitySlotRequest(
                        SLOT_DATE, LocalTime.of(9, 0), LocalTime.of(10, 0), "Room 204"));

        ArgumentCaptor<FacultyAvailabilitySlot> slotCaptor =
                ArgumentCaptor.forClass(FacultyAvailabilitySlot.class);
        verify(repository).save(slotCaptor.capture());
        InOrder writeOrder = org.mockito.Mockito.inOrder(repository);
        writeOrder.verify(repository).lockFacultyProfile(FACULTY_ID);
        writeOrder.verify(repository).countOverlappingForCreate(
                FACULTY_ID, SLOT_DATE, LocalTime.of(9, 0), LocalTime.of(10, 0));
        assertThat(slotCaptor.getValue().getFacultyId()).isEqualTo(FACULTY_ID);
        assertThat(slotCaptor.getValue().getSlotDate()).isEqualTo(SLOT_DATE);
        assertThat(slotCaptor.getValue().isActive()).isTrue();
        assertThat(response.status()).isEqualTo(AvailabilityStatus.AVAILABLE);
        assertThat(response.locationNote()).isEqualTo("Room 204");
    }

    @Test
    void listsAvailabilityForAuthenticatedFacultyWithAnExistingProfile() {
        when(repository.countActiveFacultyProfiles(FACULTY_ID)).thenReturn(1L);
        when(repository.findOwnedSlotsBetween(FACULTY_ID, SLOT_DATE, SLOT_DATE))
                .thenReturn(List.of());

        assertThat(service.listMyAvailability(FACULTY_ID, SLOT_DATE, SLOT_DATE)).isEmpty();

        verify(repository).countActiveFacultyProfiles(FACULTY_ID);
        verify(repository).findOwnedSlotsBetween(FACULTY_ID, SLOT_DATE, SLOT_DATE);
    }

    @Test
    void reportsMissingFacultyProfileAsNotFoundWhenListingAvailability() {
        when(repository.countActiveFacultyProfiles(FACULTY_ID)).thenReturn(0L);

        assertThatThrownBy(() -> service.listMyAvailability(FACULTY_ID, null, null))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(exception -> {
                    ResourceNotFoundException notFound = (ResourceNotFoundException) exception;
                    assertThat(notFound.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(notFound.getCode()).isEqualTo("FACULTY_PROFILE_NOT_FOUND");
                    assertThat(notFound.getMessage()).contains("administrator");
                });

        verify(repository, org.mockito.Mockito.never()).findOwnedSlots(FACULTY_ID);
    }

    @Test
    void reportsMissingFacultyProfileAsNotFoundWhenCreatingAvailability() {
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSlot(
                        FACULTY_ID,
                        new AvailabilitySlotRequest(
                                SLOT_DATE, LocalTime.of(9, 0), LocalTime.of(10, 0), null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("code")
                .isEqualTo("FACULTY_PROFILE_NOT_FOUND");

        verify(repository, org.mockito.Mockito.never()).save(any(FacultyAvailabilitySlot.class));
    }

    @Test
    void rejectsOverlappingSlots() {
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.countOverlappingForCreate(
                FACULTY_ID, SLOT_DATE, LocalTime.of(9, 30), LocalTime.of(10, 30)))
                .thenReturn(1L);

        assertThatThrownBy(() -> service.createSlot(
                        FACULTY_ID,
                        new AvailabilitySlotRequest(
                                SLOT_DATE, LocalTime.of(9, 30), LocalTime.of(10, 30), null)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void rejectsEndTimeThatIsNotAfterStartTime() {
        assertThatThrownBy(() -> service.createSlot(
                        FACULTY_ID,
                        new AvailabilitySlotRequest(
                                SLOT_DATE, LocalTime.of(10, 0), LocalTime.of(10, 0), null)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsPastAvailabilityDates() {
        assertThatThrownBy(() -> service.createSlot(
                        FACULTY_ID,
                        new AvailabilitySlotRequest(
                                LocalDate.now().minusDays(1),
                                LocalTime.of(9, 0),
                                LocalTime.of(10, 0),
                                null)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsAvailabilityThatStartsEarlierToday() {
        LocalTime now = LocalTime.now();
        assertThatThrownBy(() -> service.createSlot(
                        FACULTY_ID,
                        new AvailabilitySlotRequest(
                                LocalDate.now(),
                                now.minusMinutes(2),
                                now.plusMinutes(30),
                                null)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsPastDatesWhenStudentsViewAvailability1() {
        assertThatThrownBy(() -> service.listFacultyAvailability(
                        18L, LocalDate.now().minusDays(1)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsPastAvailabilityDates1acultyMembersOwnedSlot() {
        FacultyAvailabilitySlot slot = slot(LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID)).thenReturn(Optional.of(slot));
        when(repository.countBookedSlots(7L)).thenReturn(0L);
        when(repository.countPendingRequests(7L)).thenReturn(0L);
        when(repository.countOverlappingForUpdate(
                FACULTY_ID, SLOT_DATE, LocalTime.of(11, 0), LocalTime.of(12, 0), 7L))
                .thenReturn(0L);
        when(repository.save(slot)).thenReturn(slot);

        AvailabilitySlotResponse response = service.updateSlot(
                FACULTY_ID,
                7L,
                new AvailabilitySlotRequest(
                        SLOT_DATE, LocalTime.of(11, 0), LocalTime.of(12, 0), "North Hall"));

        assertThat(slot.getStartTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(slot.getEndTime()).isEqualTo(LocalTime.of(12, 0));
        assertThat(response.locationNote()).isEqualTo("North Hall");
        verify(repository).findOwnedSlotForUpdate(7L, FACULTY_ID);
    }

    @Test
    void doesNotAllowFacultyToUpdateAnotherFacultysSlot() {
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateSlot(
                        FACULTY_ID,
                        7L,
                        new AvailabilitySlotRequest(
                                SLOT_DATE, LocalTime.of(11, 0), LocalTime.of(12, 0), null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void preventsUpdatingBookedSlots() {
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID))
                .thenReturn(Optional.of(slot(LocalTime.of(9, 0), LocalTime.of(10, 0))));
        when(repository.countBookedSlots(7L)).thenReturn(1L);

        assertThatThrownBy(() -> service.updateSlot(
                        FACULTY_ID,
                        7L,
                        new AvailabilitySlotRequest(
                                SLOT_DATE, LocalTime.of(11, 0), LocalTime.of(12, 0), null)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void deletesUnreferencedAvailabilitySlots() {
        FacultyAvailabilitySlot slot = slot(LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID)).thenReturn(Optional.of(slot));
        when(repository.countBookedSlots(7L)).thenReturn(0L);
        when(repository.countPendingRequests(7L)).thenReturn(0L);
        when(repository.countMeetingRequests(7L)).thenReturn(0L);

        service.deleteSlot(FACULTY_ID, 7L);

        verify(repository).delete(slot);
    }

    @Test
    void preventsDeletingBookedSlots() {
        FacultyAvailabilitySlot slot = slot(LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID)).thenReturn(Optional.of(slot));
        when(repository.countBookedSlots(7L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteSlot(FACULTY_ID, 7L))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.CONFLICT);
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).delete(slot);
    }

    @Test
    void softDeletesSlotsWithRequestHistory() {
        FacultyAvailabilitySlot slot = slot(LocalTime.of(9, 0), LocalTime.of(10, 0));
        when(repository.lockFacultyProfile(FACULTY_ID)).thenReturn(Optional.of(FACULTY_ID));
        when(repository.findOwnedSlotForUpdate(7L, FACULTY_ID)).thenReturn(Optional.of(slot));
        when(repository.countBookedSlots(7L)).thenReturn(0L);
        when(repository.countPendingRequests(7L)).thenReturn(0L);
        when(repository.countMeetingRequests(7L)).thenReturn(1L);

        service.deleteSlot(FACULTY_ID, 7L);

        assertThat(slot.isActive()).isFalse();
        org.mockito.Mockito.verify(repository, org.mockito.Mockito.never()).delete(slot);
    }

    @Test
    void returnsStudentAvailabilityStatusWithoutExposingMeetingDetails() {
        AvailabilitySlotProjection available = projection(1L, true, false);
        AvailabilitySlotProjection booked = projection(2L, true, true);
        AvailabilitySlotProjection inactive = projection(3L, false, false);
        when(repository.countListedActiveFaculty(18L)).thenReturn(1L);
        when(repository.findListedFacultySlotsForDate(18L, SLOT_DATE))
                .thenReturn(List.of(available, booked, inactive));

        List<AvailabilitySlotResponse> response =
                service.listFacultyAvailability(18L, SLOT_DATE);

        assertThat(response).extracting(AvailabilitySlotResponse::status)
                .containsExactly(
                        AvailabilityStatus.AVAILABLE,
                        AvailabilityStatus.BOOKED,
                        AvailabilityStatus.UNAVAILABLE);
        assertThat(response).extracting(AvailabilitySlotResponse::slotId)
                .containsExactly(1L, 2L, 3L);
    }

    @Test
    void returnsEmptyAvailabilityForAnUnpublishedDate() {
        when(repository.countListedActiveFaculty(18L)).thenReturn(1L);
        when(repository.findListedFacultySlotsForDate(18L, SLOT_DATE)).thenReturn(List.of());

        assertThat(service.listFacultyAvailability(18L, SLOT_DATE)).isEmpty();
    }

    @Test
    void rejectsAvailabilityDateRangesWithOnlyOneBoundary() {
        assertThatThrownBy(() -> service.listMyAvailability(FACULTY_ID, SLOT_DATE, null))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsAvailabilityDateRangeInReverseOrder() {
        assertThatThrownBy(() -> service.listMyAvailability(
                        FACULTY_ID, SLOT_DATE, SLOT_DATE.minusDays(1)))
                .isInstanceOf(ApiException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private FacultyAvailabilitySlot slot(LocalTime start, LocalTime end) {
        return new FacultyAvailabilitySlot(FACULTY_ID, SLOT_DATE, start, end, null);
    }

    private AvailabilitySlotProjection projection(Long slotId, boolean active, boolean booked) {
        AvailabilitySlotProjection projection =
                org.mockito.Mockito.mock(AvailabilitySlotProjection.class);
        when(projection.getSlotId()).thenReturn(slotId);
        when(projection.getFacultyId()).thenReturn(18L);
        when(projection.getSlotDate()).thenReturn(SLOT_DATE);
        when(projection.getStartTime()).thenReturn(LocalTime.of(9, 0));
        when(projection.getEndTime()).thenReturn(LocalTime.of(10, 0));
        when(projection.getLocationNote()).thenReturn(null);
        when(projection.getActive()).thenReturn(active ? 1L : 0L);
        when(projection.getBooked()).thenReturn(booked ? 1L : 0L);
        return projection;
    }
}
