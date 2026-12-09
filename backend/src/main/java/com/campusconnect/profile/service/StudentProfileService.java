package com.campusconnect.profile.service;

import java.io.IOException;
import java.net.URI;
import java.util.Objects;

import com.campusconnect.auth.port.profile.StudentAccountProfile;
import com.campusconnect.auth.port.profile.StudentAccountProfilePort;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.image.ProfilePictureImageValidator;
import com.campusconnect.profile.dto.StudentProfileResponse;
import com.campusconnect.profile.dto.StudentProfilePictureContent;
import com.campusconnect.profile.dto.UpdateStudentProfileRequest;
import com.campusconnect.profile.entity.StudentProfilePicture;
import com.campusconnect.profile.repository.StudentAcademicDetailsProjection;
import com.campusconnect.profile.repository.StudentProfilePictureRepository;
import com.campusconnect.profile.repository.StudentProfileRepository;
import com.campusconnect.reference.enums.Role;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StudentProfileService {

    private static final String PROFILE_PICTURE_ENDPOINT = "/api/v1/student/profile/picture";
    private static final long MAX_PROFILE_PICTURE_BYTES =
            ProfilePictureImageValidator.MAX_IMAGE_BYTES;

    private final StudentAccountProfilePort studentAccountProfilePort;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentProfilePictureRepository studentProfilePictureRepository;

    public StudentProfileService(
            StudentAccountProfilePort studentAccountProfilePort,
            StudentProfileRepository studentProfileRepository,
            StudentProfilePictureRepository studentProfilePictureRepository) {
        this.studentAccountProfilePort = Objects.requireNonNull(
                studentAccountProfilePort, "studentAccountProfilePort must not be null");
        this.studentProfileRepository = Objects.requireNonNull(
                studentProfileRepository, "studentProfileRepository must not be null");
        this.studentProfilePictureRepository = Objects.requireNonNull(
                studentProfilePictureRepository, "studentProfilePictureRepository must not be null");
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse getProfile(Long authenticatedUserId) {
        StudentAccountProfile user = requireStudent(authenticatedUserId);
        return profileResponse(user, authenticatedUserId);
    }

    @Transactional
    public StudentProfileResponse updateProfile(
            Long authenticatedUserId, UpdateStudentProfileRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String profilePicture = normalizeProfilePicture(request.profilePicture());
        StudentAccountProfile savedUser = studentAccountProfilePort.updatePersonalDetails(
                authenticatedUserId,
                request.fullName().trim(),
                normalizeOptional(request.phone()),
                request.dateOfBirth(),
                normalizeOptional(request.address()),
                profilePicture);
        requireStudentRole(savedUser);
        if (!PROFILE_PICTURE_ENDPOINT.equals(profilePicture)) {
            studentProfilePictureRepository.deleteById(authenticatedUserId);
        } else if (!studentProfilePictureRepository.existsById(authenticatedUserId)) {
            throw invalidProfilePicture();
        }
        return profileResponse(savedUser, authenticatedUserId);
    }

    @Transactional
    public StudentProfileResponse uploadProfilePicture(Long authenticatedUserId, MultipartFile file) {
        StudentAccountProfile user = requireStudent(authenticatedUserId);
        if (file == null || file.isEmpty() || file.getSize() > MAX_PROFILE_PICTURE_BYTES) {
            throw invalidImageUpload();
        }

        byte[] imageData;
        try {
            imageData = file.getBytes();
        } catch (IOException exception) {
            throw invalidImageUpload();
        }
        if (imageData.length == 0 || imageData.length > MAX_PROFILE_PICTURE_BYTES) {
            throw invalidImageUpload();
        }

        String mediaType = ProfilePictureImageValidator.validate(imageData);
        StudentProfilePicture picture = studentProfilePictureRepository
                .findById(authenticatedUserId)
                .orElseGet(() -> new StudentProfilePicture(
                        authenticatedUserId, mediaType, imageData));
        picture.replace(mediaType, imageData);
        studentProfilePictureRepository.save(picture);
        return profileResponse(user, authenticatedUserId);
    }

    @Transactional(readOnly = true)
    public StudentProfilePictureContent getProfilePicture(Long authenticatedUserId) {
        requireStudent(authenticatedUserId);
        StudentProfilePicture picture = studentProfilePictureRepository.findById(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "PROFILE_PICTURE_NOT_FOUND", "No profile picture has been uploaded."));
        return new StudentProfilePictureContent(picture.getMediaType(), picture.getImageData());
    }

    private StudentProfileResponse profileResponse(
            StudentAccountProfile user, Long authenticatedUserId) {
        boolean hasUploadedPicture = studentProfilePictureRepository.existsById(authenticatedUserId);
        return StudentProfileResponse.from(
                user, findAcademicDetails(authenticatedUserId), hasUploadedPicture);
    }

    private StudentAccountProfile requireStudent(Long authenticatedUserId) {
        StudentAccountProfile user = studentAccountProfilePort.findByUserId(authenticatedUserId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "USER_NOT_FOUND", "The authenticated user was not found."));
        requireStudentRole(user);
        return user;
    }

    private void requireStudentRole(StudentAccountProfile user) {
        if (user.role() != Role.STUDENT) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "STUDENT_PROFILE_FORBIDDEN",
                    "Only students can access a student profile.");
        }
    }

    private StudentAcademicDetailsProjection findAcademicDetails(Long userId) {
        return studentProfileRepository.findAcademicDetailsByUserId(userId).orElse(null);
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeProfilePicture(String value) {
        String source = normalizeOptional(value);
        if (source == null) {
            return null;
        }

        try {
            URI uri = URI.create(source);
            if (source.startsWith("//") || source.indexOf('\\') >= 0) {
                throw invalidProfilePicture();
            }
            if (!uri.isAbsolute()) {
                return source;
            }
            String scheme = uri.getScheme();
            if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                    && uri.getHost() != null) {
                return source;
            }
        } catch (IllegalArgumentException exception) {
            throw invalidProfilePicture();
        }
        throw invalidProfilePicture();
    }

    private ApiException invalidProfilePicture() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_PICTURE",
                "Profile picture must be an HTTP(S) URL or a relative path.");
    }

    private ApiException invalidImageUpload() {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PROFILE_PICTURE",
                "Choose a valid JPEG or PNG image no larger than 5 MB.");
    }
}
