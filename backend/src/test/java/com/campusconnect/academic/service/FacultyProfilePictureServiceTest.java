package com.campusconnect.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Optional;
import javax.imageio.ImageIO;

import com.campusconnect.academic.entity.FacultyProfilePicture;
import com.campusconnect.academic.repository.FacultyDirectoryRepository;
import com.campusconnect.academic.repository.FacultyProfilePictureRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import com.campusconnect.common.image.ProfilePictureImageValidator;
import com.campusconnect.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class FacultyProfilePictureServiceTest {

    private final FacultyProfileRepository profileRepository =
            mock(FacultyProfileRepository.class);
    private final FacultyProfilePictureRepository pictureRepository =
            mock(FacultyProfilePictureRepository.class);
    private final FacultyDirectoryRepository directoryRepository =
            mock(FacultyDirectoryRepository.class);
    private final FacultyProfilePictureService service =
            new FacultyProfilePictureService(
                    profileRepository, pictureRepository, directoryRepository);

    @Test
    void storesValidatedPictureForAuthenticatedFacultyProfile() throws Exception {
        byte[] image = validPng();
        when(profileRepository.existsById(42L)).thenReturn(true);
        when(pictureRepository.findById(42L)).thenReturn(Optional.empty());
        when(pictureRepository.save(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String path = service.uploadOwnPicture(
                42L, new MockMultipartFile("file", "avatar.png", "text/plain", image));

        assertThat(path).isEqualTo("/api/v1/faculty/profile/picture");
        verify(pictureRepository).save(org.mockito.ArgumentMatchers.argThat(
                picture -> picture.getUserId().equals(42L)
                        && picture.getMediaType().equals("image/png")
                        && picture.getImageData().length == image.length));
    }

    @Test
    void doesNotAllowStudentsToRetrievePictureOfUnlistedFaculty() {
        when(directoryRepository.findListedFacultyById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getListedPicture(42L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("The faculty profile picture was not found.");

        verify(pictureRepository, never()).findById(42L);
    }

    @Test
    void returnsStoredPictureForListedFaculty() {
        when(directoryRepository.findListedFacultyById(42L))
                .thenReturn(Optional.of(mock(
                        com.campusconnect.academic.repository.FacultyDirectoryProjection.class)));
        when(pictureRepository.findById(42L))
                .thenReturn(Optional.of(new FacultyProfilePicture(
                        42L, "image/png", new byte[] {1, 2, 3})));

        assertThat(service.getListedPicture(42L).imageData()).containsExactly(1, 2, 3);
    }

    @Test
    void rejectsNonImageContentAndOversizedImages() throws Exception {
        when(profileRepository.existsById(42L)).thenReturn(true);
        MockMultipartFile invalid = new MockMultipartFile(
                "file", "avatar.svg", "image/svg+xml", "<svg/>".getBytes());

        assertThatThrownBy(() -> service.uploadOwnPicture(42L, invalid))
                .isInstanceOf(com.campusconnect.common.exception.ApiException.class)
                .extracting("code")
                .isEqualTo("INVALID_PROFILE_PICTURE");

        MockMultipartFile oversized = new MockMultipartFile(
                "file",
                "large.png",
                "image/png",
                new byte[(int) ProfilePictureImageValidator.MAX_IMAGE_BYTES + 1]);
        assertThatThrownBy(() -> service.uploadOwnPicture(42L, oversized))
                .isInstanceOf(com.campusconnect.common.exception.ApiException.class)
                .extracting("code")
                .isEqualTo("INVALID_PROFILE_PICTURE");
    }

    private byte[] validPng() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }
}
