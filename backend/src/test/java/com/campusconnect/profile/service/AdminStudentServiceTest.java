package com.campusconnect.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.Year;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.campusconnect.auth.port.profile.StudentAccountProfilePort;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.profile.dto.AdminStudentUpdateRequest;
import com.campusconnect.profile.dto.StudentAcademicProgramOptionResponse;
import com.campusconnect.profile.dto.StudentAcademicProfileProvisionRequest;
import com.campusconnect.profile.dto.StudentProfileResponse;
import com.campusconnect.profile.dto.UpdateStudentProfileRequest;
import com.campusconnect.profile.entity.StudentProfile;
import com.campusconnect.profile.repository.AdminStudentSummaryProjection;
import com.campusconnect.profile.repository.StudentProgramOptionProjection;
import com.campusconnect.profile.repository.StudentProfileRepository;
import com.campusconnect.reference.enums.AccountStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class AdminStudentServiceTest {

    private final StudentProfileRepository studentProfileRepository =
            mock(StudentProfileRepository.class);
    private final StudentProfileService studentProfileService = mock(StudentProfileService.class);
    private final AuditPort auditPort = mock(AuditPort.class);
    private final StudentAccountProfilePort studentAccountProfilePort =
            mock(StudentAccountProfilePort.class);
    private final AdminStudentService service = new AdminStudentService(
            studentProfileRepository, studentProfileService, auditPort, studentAccountProfilePort);

    @Test
    void listsStudentsUsingSchemaSupportedFilters() {
        AdminStudentSummaryProjection projection = mock(AdminStudentSummaryProjection.class);
        when(projection.getUserId()).thenReturn(42L);
        when(projection.getFullName()).thenReturn("Alex Student");
        when(projection.getEmail()).thenReturn("alex@example.test");
        when(projection.getAccountStatus()).thenReturn("ACTIVE");
        when(projection.getRegisteredAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
        when(studentProfileRepository.searchAdminStudents(
                "ACTIVE", 7, 2024, "alex", PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(projection), PageRequest.of(0, 20), 1));

        var result = service.listStudents(0, 20, AccountStatus.ACTIVE, 7, 2024, " alex ");

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.students()).hasSize(1);
        assertThat(result.students().getFirst().userId()).isEqualTo(42L);
        assertThat(result.students().getFirst().fullName()).isEqualTo("Alex Student");
        verify(studentProfileRepository).searchAdminStudents(
                "ACTIVE", 7, 2024, "alex", PageRequest.of(0, 20));
    }

    @Test
    void listsOnlyRepositoryProvidedActiveProgramsForTheSelectedDepartment() {
        StudentProgramOptionProjection projection = mock(StudentProgramOptionProjection.class);
        when(projection.getProgramId()).thenReturn(9);
        when(projection.getName()).thenReturn("Computer Science");
        when(projection.getCode()).thenReturn("CS");
        when(studentProfileRepository.findActiveProgramsByDepartmentId(7))
                .thenReturn(List.of(projection));

        assertThat(service.listActiveProgramsByDepartment(7))
                .containsExactly(new StudentAcademicProgramOptionResponse(
                        9, "Computer Science", "CS"));
    }

    @Test
    void updatesOnlyPermittedPersonalFieldsAndAuditsFieldNamesNotValues() {
        StudentProfileResponse current = profile("Alex Student", "555-0101", "12 Campus Road");
        StudentProfileResponse updated = profile("Alex A. Student", "555-0101", "12 Campus Road");
        when(studentProfileService.getProfile(42L)).thenReturn(current);
        when(studentProfileService.updateProfile(
                eq(42L), any(UpdateStudentProfileRequest.class))).thenReturn(updated);

        var result = service.updatePersonalDetails(
                42L,
                new AdminStudentUpdateRequest(
                        "Alex A. Student",
                        "555-0101",
                        null,
                        "12 Campus Road"),
                9L,
                "admin@example.test",
                "ADMIN");

        assertThat(result.profile().fullName()).isEqualTo("Alex A. Student");
        ArgumentCaptor<UpdateStudentProfileRequest> requestCaptor =
                ArgumentCaptor.forClass(UpdateStudentProfileRequest.class);
        verify(studentProfileService).updateProfile(eq(42L), requestCaptor.capture());
        assertThat(requestCaptor.getValue().profilePicture()).isEqualTo(current.profilePicture());

        ArgumentCaptor<AuditEvent> auditCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPort).record(auditCaptor.capture());
        assertThat(auditCaptor.getValue().action()).isEqualTo("STUDENT_PERSONAL_DETAILS_UPDATED");
        assertThat(auditCaptor.getValue().newValues())
                .isEqualTo(Map.of("changedFields", List.of("fullName")));
        assertThat(auditCaptor.getValue().newValues().toString())
                .doesNotContain("Alex", "555-0101");
    }

    @Test
    void doesNotWriteOrAuditWhenPersonalDetailsAreUnchanged() {
        StudentProfileResponse current = profile("Alex Student", "555-0101", "12 Campus Road");
        when(studentProfileService.getProfile(42L)).thenReturn(current);

        var result = service.updatePersonalDetails(
                42L,
                new AdminStudentUpdateRequest(
                        "Alex Student", "555-0101", null, "12 Campus Road"),
                9L,
                "admin@example.test",
                "ADMIN");

        assertThat(result.profile()).isSameAs(current);
        verify(studentProfileService, never()).updateProfile(
                eq(42L), any(UpdateStudentProfileRequest.class));
        verify(auditPort, never()).record(any());
    }

    @Test
    void provisionsAnOfficialAcademicProfileAndAuditsFieldNamesOnly() {
        StudentAcademicProfileProvisionRequest request = provisionRequest();
        when(studentAccountProfilePort.lockStudentUserId(42L)).thenReturn(Optional.of(42L));
        when(studentProfileRepository.findById(42L)).thenReturn(Optional.empty());
        when(studentProfileRepository.countActiveDepartmentProgram(7, 9)).thenReturn(1L);
        when(studentProfileRepository.existsByStudentNumber("ST-2024-0042")).thenReturn(false);
        StudentProfileResponse response = profile("Alex Student", "555-0101", "12 Campus Road");
        when(studentProfileService.getProfile(42L)).thenReturn(response);

        var result = service.provisionAcademicProfile(
                42L, request, 9L, "admin@example.test", "ADMIN");

        assertThat(result.profile()).isSameAs(response);
        ArgumentCaptor<StudentProfile> profileCaptor = ArgumentCaptor.forClass(StudentProfile.class);
        verify(studentProfileRepository).saveAndFlush(profileCaptor.capture());
        assertThat(profileCaptor.getValue().getUserId()).isEqualTo(42L);
        assertThat(profileCaptor.getValue().getStudentNumber()).isEqualTo("ST-2024-0042");
        assertThat(profileCaptor.getValue().getDepartmentId()).isEqualTo(7);
        assertThat(profileCaptor.getValue().getProgramId()).isEqualTo(9);
        assertThat(profileCaptor.getValue().getCurrentSemesterNumber()).isEqualTo((byte) 3);
        assertThat(profileCaptor.getValue().getAdmissionYear()).isEqualTo(Year.of(2024));

        ArgumentCaptor<AuditEvent> auditCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPort).record(auditCaptor.capture());
        assertThat(auditCaptor.getValue().action()).isEqualTo("STUDENT_ACADEMIC_PROFILE_PROVISIONED");
        assertThat(auditCaptor.getValue().newValues())
                .containsEntry("changedFields", List.of(
                        "studentNumber",
                        "departmentId",
                        "programId",
                        "currentSemesterNumber",
                        "admissionYear"));
        assertThat(auditCaptor.getValue().newValues().toString()).doesNotContain("ST-2024-0042");
    }

    @Test
    void repeatingTheSameAcademicProvisionIsIdempotent() {
        StudentAcademicProfileProvisionRequest request = provisionRequest();
        when(studentAccountProfilePort.lockStudentUserId(42L)).thenReturn(Optional.of(42L));
        when(studentProfileRepository.findById(42L)).thenReturn(Optional.of(
                new StudentProfile(42L, "ST-2024-0042", 7, 9, 3, Year.of(2024))));
        StudentProfileResponse response = profile("Alex Student", "555-0101", "12 Campus Road");
        when(studentProfileService.getProfile(42L)).thenReturn(response);

        var result = service.provisionAcademicProfile(
                42L, request, 9L, "admin@example.test", "ADMIN");

        assertThat(result.profile()).isSameAs(response);
        verify(studentProfileRepository, never()).saveAndFlush(any());
        verify(auditPort, never()).record(any());
    }

    @Test
    void refusesToOverwriteAnExistingAcademicProfile() {
        when(studentAccountProfilePort.lockStudentUserId(42L)).thenReturn(Optional.of(42L));
        when(studentProfileRepository.findById(42L)).thenReturn(Optional.of(
                new StudentProfile(42L, "ST-2023-0042", 7, 9, 3, Year.of(2023))));

        assertThatThrownBy(() -> service.provisionAcademicProfile(
                        42L, provisionRequest(), 9L, "admin@example.test", "ADMIN"))
                .isInstanceOf(ApiException.class)
                .hasMessage("The student's academic profile is already provisioned and was not changed.");
        verify(studentProfileRepository, never()).saveAndFlush(any());
        verify(auditPort, never()).record(any());
    }

    @Test
    void rejectsInactiveOrMismatchedAcademicAssignments() {
        when(studentAccountProfilePort.lockStudentUserId(42L)).thenReturn(Optional.of(42L));
        when(studentProfileRepository.findById(42L)).thenReturn(Optional.empty());
        when(studentProfileRepository.countActiveDepartmentProgram(7, 9)).thenReturn(0L);

        assertThatThrownBy(() -> service.provisionAcademicProfile(
                        42L, provisionRequest(), 9L, "admin@example.test", "ADMIN"))
                .isInstanceOf(ApiException.class)
                .hasMessage("The selected department and program must be active and belong together.");
        verify(studentProfileRepository, never()).saveAndFlush(any());
    }

    private StudentAcademicProfileProvisionRequest provisionRequest() {
        return new StudentAcademicProfileProvisionRequest("ST-2024-0042", 7, 9, 3, 2024);
    }

    private StudentProfileResponse profile(String name, String phone, String address) {
        return new StudentProfileResponse(
                name,
                "alex@example.test",
                phone,
                "Active",
                "/api/v1/student/profile/picture",
                null,
                address,
                80,
                "ST-2024-0042",
                "Science",
                "SCI",
                "Computer Science",
                "CS",
                "Undergraduate",
                3,
                "A",
                "2024",
                "Fall",
                "Odd",
                "2026-2027");
    }
}
