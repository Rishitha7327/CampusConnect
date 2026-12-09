package com.campusconnect.profile.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.Optional;
import javax.imageio.ImageIO;

import com.campusconnect.auth.port.profile.StudentAccountProfile;
import com.campusconnect.auth.port.profile.StudentAccountProfilePort;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.profile.dto.StudentProfileResponse;
import com.campusconnect.profile.dto.UpdateStudentProfileRequest;
import com.campusconnect.profile.entity.StudentProfilePicture;
import com.campusconnect.profile.repository.StudentAcademicDetailsProjection;
import com.campusconnect.profile.repository.StudentProfilePictureRepository;
import com.campusconnect.profile.repository.StudentProfileRepository;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class StudentProfileServiceTest {

    private final StudentAccountProfilePort studentAccountProfilePort =
            org.mockito.Mockito.mock(StudentAccountProfilePort.class);
    private final StudentProfileRepository studentProfileRepository =
            org.mockito.Mockito.mock(StudentProfileRepository.class);
    private final StudentProfilePictureRepository studentProfilePictureRepository =
            org.mockito.Mockito.mock(StudentProfilePictureRepository.class);
    private final StudentProfileService service =
            new StudentProfileService(
                    studentAccountProfilePort,
                    studentProfileRepository,
                    studentProfilePictureRepository);

    @Test
    void returnsPersonalAndReadOnlyAcademicDetailsForAuthenticatedStudent() {
        StudentAcademicDetailsProjection academicDetails = academicDetails();
        when(studentAccountProfilePort.findByUserId(42L))
                .thenReturn(Optional.of(studentAccountProfile()));
        when(studentProfileRepository.findAcademicDetailsByUserId(42L))
                .thenReturn(Optional.of(academicDetails));

        StudentProfileResponse response = service.getProfile(42L);

        assertThat(response.fullName()).isEqualTo("Alex Student");
        assertThat(response.email()).isEqualTo("alex@example.test");
        assertThat(response.phone()).isEqualTo("555-0101");
        assertThat(response.profilePicture()).isEqualTo("/images/alex.png");
        assertThat(response.accountStatus()).isEqualTo("Active");
        assertThat(response.profileCompletionPercentage()).isEqualTo(82);
        assertThat(response.studentNumber()).isEqualTo("ST-2026-0042");
        assertThat(response.departmentName()).isEqualTo("Computer Science");
        assertThat(response.programName()).isEqualTo("Software Engineering");
        assertThat(response.programLevel()).isEqualTo("Undergraduate");
        assertThat(response.currentSemesterNumber()).isEqualTo(3);
        assertThat(response.sectionName()).isEqualTo("A");
        assertThat(response.admissionYear()).isEqualTo("2024");
        assertThat(response.academicYearLabel()).isEqualTo("2026-2027");
        assertThat(StudentProfileResponse.class.getRecordComponents())
                .noneMatch(component -> component.getName().matches(
                        "passwordHash|role|emailVerifiedAt|statusReason|statusChanged.*"));
        verify(studentAccountProfilePort).findByUserId(42L);
        verify(studentProfileRepository).findAcademicDetailsByUserId(42L);
    }

    @Test
    void updatesOnlyPermittedPersonalFieldsAndRetainsAcademicInformation() {
        StudentAcademicDetailsProjection academicDetails = academicDetails();
        when(studentAccountProfilePort.updatePersonalDetails(
                42L,
                "Alex Updated",
                "555-0199",
                LocalDate.of(2004, 5, 6),
                "12 Campus Road",
                "https://images.example.test/alex.png"))
                .thenReturn(new StudentAccountProfile(
                        "Alex Updated", "alex@example.test", "555-0199",
                        "https://images.example.test/alex.png",
                        LocalDate.of(2004, 5, 6),
                        "12 Campus Road",
                        Role.STUDENT,
                        AccountStatus.ACTIVE));
        when(studentProfileRepository.findAcademicDetailsByUserId(42L))
                .thenReturn(Optional.of(academicDetails));

        StudentProfileResponse response = service.updateProfile(
                42L,
                new UpdateStudentProfileRequest(
                        "  Alex Updated  ",
                        "  555-0199  ",
                        LocalDate.of(2004, 5, 6),
                        "  12 Campus Road  ",
                        "  https://images.example.test/alex.png  "));

        assertThat(response.fullName()).isEqualTo("Alex Updated");
        assertThat(response.phone()).isEqualTo("555-0199");
        assertThat(response.profilePicture()).isEqualTo("https://images.example.test/alex.png");
        assertThat(response.dateOfBirth()).isEqualTo("2004-05-06");
        assertThat(response.address()).isEqualTo("12 Campus Road");
        assertThat(response.studentNumber()).isEqualTo("ST-2026-0042");
        verify(studentAccountProfilePort).updatePersonalDetails(
                42L,
                "Alex Updated",
                "555-0199",
                LocalDate.of(2004, 5, 6),
                "12 Campus Road",
                "https://images.example.test/alex.png");
        verify(studentProfileRepository).findAcademicDetailsByUserId(42L);
    }

    @Test
    void updatesPersonalDetailsWhenAcademicProfileIsNotProvisioned() {
        when(studentAccountProfilePort.updatePersonalDetails(
                42L,
                "Alex Updated",
                "555-0199",
                LocalDate.of(2004, 5, 6),
                "12 Campus Road",
                null))
                .thenReturn(new StudentAccountProfile(
                        "Alex Updated", "alex@example.test", "555-0199", null,
                        LocalDate.of(2004, 5, 6), "12 Campus Road",
                        Role.STUDENT, AccountStatus.ACTIVE));
        when(studentProfileRepository.findAcademicDetailsByUserId(42L))
                .thenReturn(Optional.empty());

        StudentProfileResponse response = service.updateProfile(
                42L,
                new UpdateStudentProfileRequest(
                        "Alex Updated", "555-0199",
                        LocalDate.of(2004, 5, 6), "12 Campus Road", null));

        assertThat(response.fullName()).isEqualTo("Alex Updated");
        assertThat(response.studentNumber()).isNull();
        assertThat(response.departmentName()).isNull();
        verify(studentAccountProfilePort).updatePersonalDetails(
                42L, "Alex Updated", "555-0199",
                LocalDate.of(2004, 5, 6), "12 Campus Road", null);
    }

    @Test
    void returnsPersonalProfileWhenAcademicRecordHasNotBeenAssigned() {
        when(studentAccountProfilePort.findByUserId(42L))
                .thenReturn(Optional.of(studentAccountProfile()));
        when(studentProfileRepository.findAcademicDetailsByUserId(42L))
                .thenReturn(Optional.empty());

        StudentProfileResponse response = service.getProfile(42L);

        assertThat(response.fullName()).isEqualTo("Alex Student");
        assertThat(response.studentNumber()).isNull();
        assertThat(response.departmentName()).isNull();
    }

    @Test
    void rejectsNonStudentUserEvenIfServiceIsInvokedDirectly() {
        StudentAccountProfile faculty = new StudentAccountProfile(
                "Faculty Member", "faculty@example.test", null, null,
                null, null, Role.FACULTY, AccountStatus.ACTIVE);
        when(studentAccountProfilePort.findByUserId(42L)).thenReturn(Optional.of(faculty));

        assertThatThrownBy(() -> service.getProfile(42L))
                .isInstanceOf(ApiException.class)
                .satisfies(error -> {
                    ApiException apiException = (ApiException) error;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(apiException.getCode()).isEqualTo("STUDENT_PROFILE_FORBIDDEN");
                });
    }

    @Test
    void rejectsUnsafeProfilePictureProtocols() {
        assertThatThrownBy(() -> service.updateProfile(
                42L,
                new UpdateStudentProfileRequest("Alex Student", null, null, null, "javascript:alert(1)")))
                .isInstanceOf(ApiException.class)
                .satisfies(error ->
                        assertThat(((ApiException) error).getCode())
                                .isEqualTo("INVALID_PROFILE_PICTURE"));
        verify(studentAccountProfilePort, org.mockito.Mockito.never())
                .updatePersonalDetails(
                        org.mockito.ArgumentMatchers.eq(42L),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void storesValidatedImageBytesAndReportsTheAuthenticatedPictureEndpoint() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", output);
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.png", "text/plain", output.toByteArray());
        when(studentAccountProfilePort.findByUserId(42L))
                .thenReturn(Optional.of(studentAccountProfile()));
        when(studentProfilePictureRepository.findById(42L)).thenReturn(Optional.empty());
        when(studentProfilePictureRepository.existsById(42L)).thenReturn(true);
        when(studentProfilePictureRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(studentProfileRepository.findAcademicDetailsByUserId(42L))
                .thenReturn(Optional.empty());

        StudentProfileResponse response = service.uploadProfilePicture(42L, file);

        assertThat(response.profilePicture()).isEqualTo("/api/v1/student/profile/picture");
        verify(studentProfilePictureRepository).save(
                org.mockito.ArgumentMatchers.argThat(picture ->
                        picture.getUserId().equals(42L)
                                && picture.getMediaType().equals("image/png")
                                && picture.getImageData().length == output.size()));
    }

    @Test
    void rejectsUnsupportedImageContentWithoutSavingIt() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar.svg", "image/svg+xml", "<svg/>".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        when(studentAccountProfilePort.findByUserId(42L))
                .thenReturn(Optional.of(studentAccountProfile()));

        assertThatThrownBy(() -> service.uploadProfilePicture(42L, file))
                .isInstanceOf(ApiException.class)
                .satisfies(error ->
                        assertThat(((ApiException) error).getCode())
                                .isEqualTo("INVALID_PROFILE_PICTURE"));
        verifyNoInteractions(studentProfilePictureRepository);
    }

    @Test
    void rejectsProfilePicturesLargerThanFiveMegabytesBeforeSaving() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large.png",
                "image/png",
                new byte[5 * 1024 * 1024 + 1]);
        when(studentAccountProfilePort.findByUserId(42L))
                .thenReturn(Optional.of(studentAccountProfile()));

        assertThatThrownBy(() -> service.uploadProfilePicture(42L, file))
                .isInstanceOf(ApiException.class)
                .satisfies(error ->
                        assertThat(((ApiException) error).getCode())
                                .isEqualTo("INVALID_PROFILE_PICTURE"));
        verifyNoInteractions(studentProfilePictureRepository);
    }

    @Test
    void reportsMissingAuthenticatedUser() {
        when(studentAccountProfilePort.findByUserId(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProfile(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("The authenticated user was not found.");
    }

    private StudentAccountProfile studentAccountProfile() {
        return new StudentAccountProfile(
                "Alex Student",
                "alex@example.test",
                "555-0101",
                "/images/alex.png",
                null,
                null,
                Role.STUDENT,
                AccountStatus.ACTIVE);
    }

    private StudentAcademicDetailsProjection academicDetails() {
        StudentAcademicDetailsProjection projection =
                org.mockito.Mockito.mock(StudentAcademicDetailsProjection.class);
        when(projection.getStudentNumber()).thenReturn("ST-2026-0042");
        when(projection.getDepartmentName()).thenReturn("Computer Science");
        when(projection.getDepartmentCode()).thenReturn("CS");
        when(projection.getProgramName()).thenReturn("Software Engineering");
        when(projection.getProgramCode()).thenReturn("BSE");
        when(projection.getProgramLevel()).thenReturn("Undergraduate");
        when(projection.getCurrentSemesterNumber()).thenReturn(3);
        when(projection.getSectionName()).thenReturn("A");
        when(projection.getAdmissionYear()).thenReturn("2024");
        when(projection.getSemesterName()).thenReturn("Fall");
        when(projection.getTermTypeName()).thenReturn("Odd");
        when(projection.getAcademicYearLabel()).thenReturn("2026-2027");
        return projection;
    }
}
