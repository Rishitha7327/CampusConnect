package com.campusconnect.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import com.campusconnect.academic.dto.FacultyProfileRecordResponse;
import com.campusconnect.academic.dto.FacultyProfileUpsertRequest;
import com.campusconnect.academic.dto.FacultyProfessionalProfileRequest;
import com.campusconnect.academic.dto.DepartmentOptionResponse;
import com.campusconnect.academic.entity.FacultyCabin;
import com.campusconnect.academic.entity.FacultyProfile;
import com.campusconnect.academic.repository.FacultyCabinRepository;
import com.campusconnect.academic.repository.DepartmentOptionProjection;
import com.campusconnect.academic.repository.FacultyProfileDetailsProjection;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccount;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccountPort;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

class FacultyProfileServiceTest {

    private static final Long USER_ID = 42L;
    private static final Long ADMIN_ID = 9L;
    private static final String ADMIN_EMAIL = "admin@example.test";
    private static final String FACULTY_NUMBER = "F-2042";

    private final FacultyProvisioningAccountPort facultyProvisioningAccountPort =
            mock(FacultyProvisioningAccountPort.class);
    private final FacultyProfileRepository facultyProfileRepository =
            mock(FacultyProfileRepository.class);
    private final FacultyCabinRepository facultyCabinRepository =
            mock(FacultyCabinRepository.class);
    private final AuditPort auditPort = mock(AuditPort.class);
    private final FacultyProfileService service =
            new FacultyProfileService(
                    facultyProvisioningAccountPort,
                    facultyProfileRepository,
                    facultyCabinRepository,
                    auditPort);
    private FacultyProvisioningAccount facultyAccount;

    @BeforeEach
    void setUp() {
        facultyAccount = new FacultyProvisioningAccount(
                USER_ID, Role.FACULTY, AccountStatus.ACTIVE, true);
        when(facultyProvisioningAccountPort.findForProvisioning(USER_ID))
                .thenReturn(Optional.of(facultyAccount));
        when(facultyProfileRepository.countActiveDepartmentsById(7)).thenReturn(1L);
        when(facultyProfileRepository.countDepartmentsById(7)).thenReturn(1L);
        when(facultyProfileRepository.existsByFacultyNumber(FACULTY_NUMBER)).thenReturn(false);
        when(facultyProfileRepository.saveAndFlush(any(FacultyProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        FacultyProfileDetailsProjection details = detailsProjection();
        when(facultyProfileRepository.findDetailsByUserId(USER_ID))
                .thenReturn(Optional.of(details));
    }

    @Test
    void provisionsApprovedFacultyUsingTheExistingUserId() {
        FacultyProfileRecordResponse response =
                service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN");

        ArgumentCaptor<FacultyProfile> profileCaptor =
                ArgumentCaptor.forClass(FacultyProfile.class);
        verify(facultyProfileRepository).saveAndFlush(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(profileCaptor.getValue().getFacultyNumber()).isEqualTo(FACULTY_NUMBER);
        assertThat(profileCaptor.getValue().getDepartmentId()).isEqualTo(7);
        assertThat(response.userId()).isEqualTo(USER_ID);
        assertThat(response.name()).isEqualTo("Dr. Example");
        assertThat(response.facultyNumber()).isEqualTo(FACULTY_NUMBER);
        verify(facultyProvisioningAccountPort).findForProvisioning(USER_ID);
        ArgumentCaptor<AuditEvent> auditCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPort).record(auditCaptor.capture());
        assertThat(auditCaptor.getValue().action()).isEqualTo("FACULTY_PROFILE_PROVISIONED");
        assertThat(auditCaptor.getValue().actorUserId()).isEqualTo(ADMIN_ID);
        assertThat(auditCaptor.getValue().entityId()).isEqualTo(USER_ID.toString());
    }

    @Test
    void provisionsContactAndCabinDetailsOnTheExistingFacultyAccount() {
        FacultyCabin cabin = mock(FacultyCabin.class);
        when(cabin.getCabinId()).thenReturn(12);
        when(facultyCabinRepository.findByBuildingAndFloorAndRoomNumber("North", "2", "204"))
                .thenReturn(Optional.empty());
        when(facultyCabinRepository.saveAndFlush(any(FacultyCabin.class))).thenReturn(cabin);

        service.createProfile(
                USER_ID,
                new FacultyProfileUpsertRequest(
                        FACULTY_NUMBER,
                        7,
                        "Professor",
                        "Ph.D.",
                        "Distributed systems",
                        "Faculty biography",
                        "Teaching and industry experience",
                        LocalDate.of(2020, 8, 1),
                        true,
                        "+1 555 0100",
                        "North",
                        "2",
                        "204",
                        "Near the library"),
                ADMIN_ID,
                ADMIN_EMAIL,
                "ADMIN");

        ArgumentCaptor<FacultyProfile> profileCaptor =
                ArgumentCaptor.forClass(FacultyProfile.class);
        verify(facultyProfileRepository).saveAndFlush(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getCabinId()).isEqualTo(12);
        verify(facultyProvisioningAccountPort).updatePhone(USER_ID, "+1 555 0100");
        verify(facultyCabinRepository).saveAndFlush(any(FacultyCabin.class));
    }

    @Test
    void rejectsProvisioningForANonexistentUser() {
        when(facultyProvisioningAccountPort.findForProvisioning(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiException.getCode()).isEqualTo("USER_NOT_FOUND");
                });

        verify(facultyProfileRepository, never()).saveAndFlush(any(FacultyProfile.class));
    }

    @Test
    void rejectsDuplicateProfileForTheSameUser() {
        when(facultyProfileRepository.existsById(USER_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("FACULTY_PROFILE_ALREADY_EXISTS");

        verify(facultyProfileRepository, never()).saveAndFlush(any(FacultyProfile.class));
    }

    @Test
    void rejectsDuplicateFacultyNumber() {
        when(facultyProfileRepository.existsByFacultyNumber(FACULTY_NUMBER)).thenReturn(true);

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("FACULTY_NUMBER_ALREADY_EXISTS");

        verify(facultyProfileRepository, never()).saveAndFlush(any(FacultyProfile.class));
    }

    @Test
    void rejectsUnverifiedOrInactiveFacultyAccounts() {
        facultyAccount = new FacultyProvisioningAccount(
                USER_ID, Role.FACULTY, AccountStatus.ACTIVE, false);
        when(facultyProvisioningAccountPort.findForProvisioning(USER_ID))
                .thenReturn(Optional.of(facultyAccount));

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("FACULTY_PROFILE_USER_INELIGIBLE");

        verify(facultyProfileRepository, never()).saveAndFlush(any(FacultyProfile.class));
    }

    @Test
    void rejectsUsersWithARoleOtherThanFaculty() {
        facultyAccount = new FacultyProvisioningAccount(
                USER_ID, Role.STUDENT, AccountStatus.ACTIVE, true);
        when(facultyProvisioningAccountPort.findForProvisioning(USER_ID))
                .thenReturn(Optional.of(facultyAccount));

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("FACULTY_PROFILE_USER_INELIGIBLE");

        verify(facultyProfileRepository, never()).saveAndFlush(any(FacultyProfile.class));
    }

    @Test
    void mapsConcurrentUniqueConstraintConflictToASafeConflictResponse() {
        when(facultyProfileRepository.saveAndFlush(any(FacultyProfile.class)))
                .thenThrow(new DataIntegrityViolationException("database detail"));

        assertThatThrownBy(() -> service.createProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiException.getCode()).isEqualTo("FACULTY_PROFILE_CONFLICT");
                    assertThat(apiException.getMessage()).doesNotContain("database detail");
                });
    }

    @Test
    void updatesAnExistingFacultyProfileWithoutChangingItsUserId() {
        FacultyProfile profile = new FacultyProfile(
                USER_ID, "F-OLD", 7, "Lecturer", null, null, null, null, true);
        when(facultyProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(facultyProfileRepository.existsByFacultyNumberAndUserIdNot(FACULTY_NUMBER, USER_ID))
                .thenReturn(false);

        FacultyProfileRecordResponse response =
                service.updateProfile(
                        USER_ID, request(FACULTY_NUMBER), ADMIN_ID, ADMIN_EMAIL, "ADMIN");

        assertThat(profile.getUserId()).isEqualTo(USER_ID);
        assertThat(profile.getFacultyNumber()).isEqualTo(FACULTY_NUMBER);
        assertThat(profile.getDesignation()).isEqualTo("Professor");
        assertThat(response.userId()).isEqualTo(USER_ID);
    }

    @Test
    void facultyCanReadTheirOwnProfileByAuthenticatedUserId() {
        FacultyProfileDetailsProjection details = detailsProjection();
        when(facultyProfileRepository.findDetailsByUserId(USER_ID))
                .thenReturn(Optional.of(details));

        FacultyProfileRecordResponse response = service.getProfile(USER_ID);

        assertThat(response.userId()).isEqualTo(USER_ID);
        assertThat(response.email()).isEqualTo("faculty@example.test");
        verify(facultyProfileRepository).findDetailsByUserId(USER_ID);
    }

    @Test
    void facultyCanEditProfessionalDetailsWithoutChangingAdminManagedIdentityFields() {
        FacultyProfile profile = new FacultyProfile(
                USER_ID, "F-2042", 7, "Lecturer", "M.Sc.", "Networks",
                "Old biography", "Old experience", LocalDate.of(2018, 8, 1), false);
        when(facultyProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));

        FacultyProfileRecordResponse response = service.updateOwnProfessionalProfile(
                USER_ID,
                new FacultyProfessionalProfileRequest(
                        7,
                        "Associate Professor",
                        "Ph.D.",
                        "Distributed systems",
                        "Updated biography",
                        "Industry and teaching experience",
                        true));

        assertThat(profile.getFacultyNumber()).isEqualTo("F-2042");
        assertThat(profile.getJoinedOn()).isEqualTo(LocalDate.of(2018, 8, 1));
        assertThat(profile.getDepartmentId()).isEqualTo(7);
        assertThat(profile.getDesignation()).isEqualTo("Associate Professor");
        assertThat(profile.getProfessionalExperience())
                .isEqualTo("Industry and teaching experience");
        assertThat(profile.isListedInDirectory()).isTrue();
        assertThat(response.userId()).isEqualTo(USER_ID);
        verify(facultyProfileRepository).saveAndFlush(profile);
    }

    @Test
    void facultyCanEditTheirProfileWhenItsExistingDepartmentIsInactive() {
        FacultyProfile profile = new FacultyProfile(
                USER_ID, FACULTY_NUMBER, 7, "Lecturer", null, null, null, null, true);
        when(facultyProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(facultyProfileRepository.countActiveDepartmentsById(7)).thenReturn(0L);
        when(facultyProfileRepository.countDepartmentsById(7)).thenReturn(1L);

        service.updateOwnProfessionalProfile(
                USER_ID,
                new FacultyProfessionalProfileRequest(
                        7, "Associate Professor", null, null, null, null, true));

        assertThat(profile.getDepartmentId()).isEqualTo(7);
        assertThat(profile.getDesignation()).isEqualTo("Associate Professor");
        verify(facultyProfileRepository, never()).countActiveDepartmentsById(7);
    }

    @Test
    void facultyProvisioningOptionsContainOnlyActiveDepartments() {
        DepartmentOptionProjection activeDepartment = mock(DepartmentOptionProjection.class);
        when(activeDepartment.getDepartmentId()).thenReturn(7);
        when(activeDepartment.getCode()).thenReturn("SCI");
        when(activeDepartment.getName()).thenReturn("Science");
        when(facultyProfileRepository.findActiveDepartments()).thenReturn(List.of(activeDepartment));

        assertThat(service.listDepartments())
                .containsExactly(new DepartmentOptionResponse(7, "SCI", "Science"));
    }

    @Test
    void administratorCanDeactivateAndReactivateAnExistingProfile() {
        FacultyProfile profile = new FacultyProfile(
                USER_ID, FACULTY_NUMBER, 7, "Professor", null, null, null, null, true);
        FacultyProfileDetailsProjection inactiveDetails = detailsProjection(0L);
        FacultyProfileDetailsProjection activeDetails = detailsProjection(1L);
        AtomicInteger profileReads = new AtomicInteger();
        when(facultyProfileRepository.findById(USER_ID)).thenReturn(Optional.of(profile));
        when(facultyProfileRepository.findDetailsByUserId(USER_ID))
                .thenAnswer(invocation -> profileReads.getAndIncrement() == 0
                        ? Optional.of(inactiveDetails)
                        : Optional.of(activeDetails));

        FacultyProfileRecordResponse inactiveResponse = service.setProfileActive(
                USER_ID, false, ADMIN_ID, ADMIN_EMAIL, "ADMIN");

        assertThat(profile.isActive()).isFalse();
        assertThat(inactiveResponse.active()).isFalse();

        FacultyProfileRecordResponse activeResponse = service.setProfileActive(
                USER_ID, true, ADMIN_ID, ADMIN_EMAIL, "ADMIN");

        assertThat(profile.isActive()).isTrue();
        assertThat(activeResponse.active()).isTrue();
        verify(facultyProfileRepository, times(2)).saveAndFlush(profile);
    }

    @Test
    void missingFacultyProfileReturnsNotFound() {
        when(facultyProfileRepository.findDetailsByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProfile(USER_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .satisfies(exception -> {
                    ResourceNotFoundException notFound = (ResourceNotFoundException) exception;
                    assertThat(notFound.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(notFound.getCode()).isEqualTo("FACULTY_PROFILE_NOT_FOUND");
                });
    }

    private FacultyProfileUpsertRequest request(String facultyNumber) {
        return new FacultyProfileUpsertRequest(
                facultyNumber,
                7,
                "Professor",
                "Ph.D.",
                "Distributed systems",
                "Faculty biography",
                "Teaching and industry experience",
                LocalDate.of(2020, 8, 1),
                true,
                null,
                null,
                null,
                null,
                null);
    }

    private FacultyProfileDetailsProjection detailsProjection() {
        return detailsProjection(1L);
    }

    private FacultyProfileDetailsProjection detailsProjection(Long active) {
        FacultyProfileDetailsProjection projection =
                mock(FacultyProfileDetailsProjection.class);
        when(projection.getUserId()).thenReturn(USER_ID);
        when(projection.getName()).thenReturn("Dr. Example");
        when(projection.getEmail()).thenReturn("faculty@example.test");
        when(projection.getFacultyNumber()).thenReturn(FACULTY_NUMBER);
        when(projection.getDepartmentId()).thenReturn(7);
        when(projection.getDepartmentCode()).thenReturn("SCI");
        when(projection.getDepartmentName()).thenReturn("Science");
        when(projection.getDesignation()).thenReturn("Professor");
        when(projection.getQualification()).thenReturn("Ph.D.");
        when(projection.getResearchInterests()).thenReturn("Distributed systems");
        when(projection.getBiography()).thenReturn("Faculty biography");
        when(projection.getProfessionalExperience()).thenReturn("Teaching and industry experience");
        when(projection.getProfilePicture()).thenReturn(null);
        when(projection.getJoinedOn()).thenReturn(LocalDate.of(2020, 8, 1));
        when(projection.getListedInDirectory()).thenReturn(1L);
        when(projection.getActive()).thenReturn(active);
        return projection;
    }
}
