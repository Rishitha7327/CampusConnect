package com.campusconnect.academic.service;

import java.io.IOException;
import java.util.Objects;

import com.campusconnect.academic.dto.FacultyProfilePictureContent;
import com.campusconnect.academic.entity.FacultyProfilePicture;
import com.campusconnect.academic.repository.FacultyDirectoryRepository;
import com.campusconnect.academic.repository.FacultyProfilePictureRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.image.ProfilePictureImageValidator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FacultyProfilePictureService {

    private static final String PICTURE_NOT_FOUND_MESSAGE =
            "The faculty profile picture was not found.";

    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultyProfilePictureRepository pictureRepository;
    private final FacultyDirectoryRepository facultyDirectoryRepository;

    public FacultyProfilePictureService(
            FacultyProfileRepository facultyProfileRepository,
            FacultyProfilePictureRepository pictureRepository,
            FacultyDirectoryRepository facultyDirectoryRepository) {
        this.facultyProfileRepository = Objects.requireNonNull(
                facultyProfileRepository, "facultyProfileRepository must not be null");
        this.pictureRepository = Objects.requireNonNull(
                pictureRepository, "pictureRepository must not be null");
        this.facultyDirectoryRepository = Objects.requireNonNull(
                facultyDirectoryRepository, "facultyDirectoryRepository must not be null");
    }

    @Transactional
    public String uploadOwnPicture(Long authenticatedUserId, MultipartFile file) {
        requireProfile(authenticatedUserId);
        if (file == null || file.isEmpty()
                || file.getSize() > ProfilePictureImageValidator.MAX_IMAGE_BYTES) {
            throw invalidImageUpload();
        }

        byte[] imageData;
        try {
            imageData = file.getBytes();
        } catch (IOException exception) {
            throw invalidImageUpload();
        }
        String mediaType = ProfilePictureImageValidator.validate(imageData);
        FacultyProfilePicture picture = pictureRepository.findById(authenticatedUserId)
                .orElseGet(() -> new FacultyProfilePicture(authenticatedUserId, mediaType, imageData));
        picture.replace(mediaType, imageData);
        pictureRepository.save(picture);
        return "/api/v1/faculty/profile/picture";
    }

    @Transactional(readOnly = true)
    public FacultyProfilePictureContent getOwnPicture(Long authenticatedUserId) {
        requireProfile(authenticatedUserId);
        return loadPicture(authenticatedUserId);
    }

    @Transactional(readOnly = true)
    public FacultyProfilePictureContent getListedPicture(Long facultyId) {
        if (facultyDirectoryRepository.findListedFacultyById(facultyId).isEmpty()) {
            throw pictureNotFound();
        }
        return loadPicture(facultyId);
    }

    private void requireProfile(Long authenticatedUserId) {
        if (!facultyProfileRepository.existsById(authenticatedUserId)) {
            throw new ResourceNotFoundException(
                    "FACULTY_PROFILE_NOT_FOUND", "The faculty profile was not found.");
        }
    }

    private FacultyProfilePictureContent loadPicture(Long userId) {
        FacultyProfilePicture picture = pictureRepository.findById(userId)
                .orElseThrow(this::pictureNotFound);
        return new FacultyProfilePictureContent(picture.getMediaType(), picture.getImageData());
    }

    private ResourceNotFoundException pictureNotFound() {
        return new ResourceNotFoundException("PROFILE_PICTURE_NOT_FOUND", PICTURE_NOT_FOUND_MESSAGE);
    }

    private ApiException invalidImageUpload() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_PICTURE",
                "Choose a valid JPEG or PNG image no larger than 5 MB.");
    }
}
