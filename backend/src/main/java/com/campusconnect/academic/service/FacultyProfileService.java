package com.campusconnect.academic.service;

import java.util.Objects;
import java.util.Map;

import com.campusconnect.academic.dto.DepartmentOptionResponse;
import com.campusconnect.academic.dto.FacultyProfileAdminPageResponse;
import com.campusconnect.academic.dto.FacultyProfileCandidatePageResponse;
import com.campusconnect.academic.dto.FacultyProfileCandidateResponse;
import com.campusconnect.academic.dto.FacultyProfessionalProfileRequest;
import com.campusconnect.academic.dto.FacultyProfileRecordResponse;
import com.campusconnect.academic.dto.FacultyProfileUpsertRequest;
import com.campusconnect.academic.entity.FacultyCabin;
import com.campusconnect.academic.entity.FacultyProfile;
import com.campusconnect.academic.repository.FacultyCabinRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccount;
import com.campusconnect.auth.port.faculty.FacultyProvisioningAccountPort;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyProfileService {

    private final FacultyProvisioningAccountPort facultyProvisioningAccountPort;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultyCabinRepository facultyCabinRepository;
    private final AuditPort auditPort;

    public FacultyProfileService(
            FacultyProvisioningAccountPort facultyProvisioningAccountPort,
            FacultyProfileRepository facultyProfileRepository,
            FacultyCabinRepository facultyCabinRepository,
            AuditPort auditPort) {
        this.facultyProvisioningAccountPort = Objects.requireNonNull(
                facultyProvisioningAccountPort, "facultyProvisioningAccountPort must not be null");
        this.facultyProfileRepository = Objects.requireNonNull(
                facultyProfileRepository, "facultyProfileRepository must not be null");
        this.facultyCabinRepository = Objects.requireNonNull(
                facultyCabinRepository, "facultyCabinRepository must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
    }

    @Transactional(readOnly = true)
    public FacultyProfileCandidatePageResponse listPendingProfiles(
            int page, int size, String search) {
        String normalizedSearch = normalizeOptional(search);
        Page<FacultyProfileCandidateResponse> candidates =
                facultyProfileRepository.findApprovedFacultyWithoutProfile(
                                normalizedSearch, PageRequest.of(page, size))
                        .map(FacultyProfileCandidateResponse::from);
        return new FacultyProfileCandidatePageResponse(
                candidates.getContent(),
                candidates.getNumber(),
                candidates.getSize(),
                candidates.getTotalElements(),
                candidates.getTotalPages());
    }

    @Transactional(readOnly = true)
    public FacultyProfileAdminPageResponse listProfiles(int page, int size, String search) {
        String normalizedSearch = normalizeOptional(search);
        Page<FacultyProfileRecordResponse> profiles =
                facultyProfileRepository.findApprovedProfiles(
                                normalizedSearch, PageRequest.of(page, size))
                        .map(FacultyProfileRecordResponse::from);
        return new FacultyProfileAdminPageResponse(
                profiles.getContent(),
                profiles.getNumber(),
                profiles.getSize(),
                profiles.getTotalElements(),
                profiles.getTotalPages());
    }

    @Transactional(readOnly = true)
    public java.util.List<DepartmentOptionResponse> listDepartments() {
        return facultyProfileRepository.findActiveDepartments().stream()
                .map(DepartmentOptionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public FacultyProfileRecordResponse getProfile(Long userId) {
        return facultyProfileRepository.findDetailsByUserId(userId)
                .map(FacultyProfileRecordResponse::from)
                .orElseThrow(this::profileNotFound);
    }

    @Transactional
    public FacultyProfileRecordResponse createProfile(
            Long userId,
            FacultyProfileUpsertRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        FacultyProvisioningAccount account = requireEligibleFaculty(userId);
        validateRequest(request);
        if (facultyProfileRepository.existsById(userId)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "FACULTY_PROFILE_ALREADY_EXISTS",
                    "This faculty account already has a profile.");
        }
        validateDepartment(request.departmentId());
        String facultyNumber = normalizeRequired(request.facultyNumber());
        if (facultyProfileRepository.existsByFacultyNumber(facultyNumber)) {
            throw duplicateFacultyNumber();
        }

        FacultyProfile profile = new FacultyProfile(
                account.userId(),
                facultyNumber,
                request.departmentId(),
                normalizeRequired(request.designation()),
                normalizeOptional(request.qualification()),
                normalizeOptional(request.researchInterests()),
                normalizeOptional(request.biography()),
                normalizeOptional(request.professionalExperience()),
                request.joinedOn(),
                request.listedInDirectory());
        profile.assignCabin(resolveCabin(request, null));
        saveProfile(profile);
        updateAccountPhone(userId, request.phone());
        recordAdminProfileAudit(
                actorId, actorEmail, actorRole, "FACULTY_PROFILE_PROVISIONED", null, profile);
        return getProfile(userId);
    }

    @Transactional
    public FacultyProfileRecordResponse updateProfile(
            Long userId,
            FacultyProfileUpsertRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        requireEligibleFaculty(userId);
        validateRequest(request);
        FacultyProfile profile = facultyProfileRepository.findById(userId)
                .orElseThrow(this::profileNotFound);
        Map<String, Object> oldValues = profileAuditValues(profile);
        validateDepartmentForUpdate(request.departmentId(), profile.getDepartmentId());

        String facultyNumber = normalizeRequired(request.facultyNumber());
        if (facultyProfileRepository.existsByFacultyNumberAndUserIdNot(facultyNumber, userId)) {
            throw duplicateFacultyNumber();
        }
        profile.updateDetails(
                facultyNumber,
                request.departmentId(),
                normalizeRequired(request.designation()),
                normalizeOptional(request.qualification()),
                normalizeOptional(request.researchInterests()),
                normalizeOptional(request.biography()),
                normalizeOptional(request.professionalExperience()),
                request.joinedOn(),
                request.listedInDirectory());
        profile.assignCabin(resolveCabin(request, profile.getCabinId()));
        saveProfile(profile);
        updateAccountPhone(userId, request.phone());
        recordAdminProfileAudit(
                actorId, actorEmail, actorRole, "FACULTY_PROFILE_UPDATED", oldValues, profile);
        return getProfile(userId);
    }

    @Transactional
    public FacultyProfileRecordResponse setProfileActive(
            Long userId,
            boolean active,
            Long actorId,
            String actorEmail,
            String actorRole) {
        requireEligibleFaculty(userId);
        FacultyProfile profile = facultyProfileRepository.findById(userId)
                .orElseThrow(this::profileNotFound);
        if (profile.isActive() != active) {
            Map<String, Object> oldValues = profileAuditValues(profile);
            profile.setActive(active);
            saveProfile(profile);
            recordAdminProfileAudit(
                    actorId, actorEmail, actorRole, "FACULTY_PROFILE_STATUS_CHANGED",
                    oldValues, profile);
        }
        return getProfile(userId);
    }

    @Transactional
    public FacultyProfileRecordResponse updateOwnProfessionalProfile(
            Long authenticatedUserId, FacultyProfessionalProfileRequest request) {
        requireEligibleFaculty(authenticatedUserId);
        validateProfessionalRequest(request);
        FacultyProfile profile = facultyProfileRepository.findById(authenticatedUserId)
                .orElseThrow(this::profileNotFound);
        validateDepartmentForUpdate(request.departmentId(), profile.getDepartmentId());
        profile.updateDetails(
                profile.getFacultyNumber(),
                request.departmentId(),
                normalizeRequired(request.designation()),
                normalizeOptional(request.qualification()),
                normalizeOptional(request.researchInterests()),
                normalizeOptional(request.biography()),
                normalizeOptional(request.professionalExperience()),
                profile.getJoinedOn(),
                request.listedInDirectory());
        saveProfile(profile);
        return getProfile(authenticatedUserId);
    }

    private FacultyProvisioningAccount requireEligibleFaculty(Long userId) {
        FacultyProvisioningAccount account = facultyProvisioningAccountPort.findForProvisioning(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "The selected user was not found."));
        if (account.role() != Role.FACULTY
                || account.accountStatus() != AccountStatus.ACTIVE
                || !account.emailVerified()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "FACULTY_PROFILE_USER_INELIGIBLE",
                    "Only active, email-verified faculty accounts can have a faculty profile.");
        }
        return account;
    }

    private void validateRequest(FacultyProfileUpsertRequest request) {
        if (request == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST, "INVALID_FACULTY_PROFILE", "A profile is required.");
        }
    }

    private void validateProfessionalRequest(FacultyProfessionalProfileRequest request) {
        if (request == null
                || request.departmentId() == null
                || request.departmentId() <= 0
                || request.designation() == null
                || request.designation().isBlank()
                || request.listedInDirectory() == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_FACULTY_PROFILE",
                    "Department, designation, and directory status are required.");
        }
    }

    private void validateDepartment(Integer departmentId) {
        if (facultyProfileRepository.countActiveDepartmentsById(departmentId) == 0) {
            throw new ResourceNotFoundException(
                    "DEPARTMENT_NOT_FOUND", "The selected department is unavailable.");
        }
    }

    private void validateDepartmentForUpdate(Integer departmentId, Integer currentDepartmentId) {
        if (Objects.equals(departmentId, currentDepartmentId)) {
            if (facultyProfileRepository.countDepartmentsById(departmentId) == 0) {
                throw new ResourceNotFoundException(
                        "DEPARTMENT_NOT_FOUND", "The selected department is unavailable.");
            }
            return;
        }
        validateDepartment(departmentId);
    }

    private void saveProfile(FacultyProfile profile) {
        try {
            facultyProfileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "FACULTY_PROFILE_CONFLICT",
                    "The faculty profile conflicts with an existing record.");
        }
    }

    private Integer resolveCabin(FacultyProfileUpsertRequest request, Integer existingCabinId) {
        if (request.cabinBuilding() == null
                && request.cabinFloor() == null
                && request.cabinRoom() == null
                && request.cabinDescription() == null) {
            return existingCabinId;
        }

        String building = normalizeOptional(request.cabinBuilding());
        String floor = normalizeOptional(request.cabinFloor());
        String room = normalizeOptional(request.cabinRoom());
        String description = normalizeOptional(request.cabinDescription());
        if (building == null && floor == null && room == null && description == null) {
            return null;
        }
        if (building == null || room == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_FACULTY_CABIN",
                    "A cabin building and room number are required when assigning a location.");
        }

        String normalizedFloor = floor == null ? "" : floor;
        return facultyCabinRepository
                .findByBuildingAndFloorAndRoomNumber(building, normalizedFloor, room)
                .map(FacultyCabin::getCabinId)
                .orElseGet(() -> createCabin(
                        building, normalizedFloor, room, description));
    }

    private Integer createCabin(
            String building, String floor, String room, String description) {
        try {
            return facultyCabinRepository.saveAndFlush(
                    new FacultyCabin(building, floor, room, description)).getCabinId();
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "FACULTY_CABIN_CONFLICT",
                    "The cabin location conflicts with an existing location.");
        }
    }

    private void updateAccountPhone(Long userId, String phone) {
        if (phone != null) {
            facultyProvisioningAccountPort.updatePhone(userId, normalizeOptional(phone));
        }
    }

    private void recordAdminProfileAudit(
            Long actorId,
            String actorEmail,
            String actorRole,
            String action,
            Map<String, Object> oldValues,
            FacultyProfile profile) {
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                action,
                "FACULTY_PROFILE",
                profile.getUserId().toString(),
                oldValues,
                profileAuditValues(profile),
                null,
                null));
    }

    private Map<String, Object> profileAuditValues(FacultyProfile profile) {
        return Map.of(
                "facultyNumber", profile.getFacultyNumber(),
                "departmentId", profile.getDepartmentId(),
                "designation", profile.getDesignation(),
                "active", profile.isActive());
    }

    private ResourceNotFoundException profileNotFound() {
        return new ResourceNotFoundException(
                "FACULTY_PROFILE_NOT_FOUND", "The faculty profile was not found.");
    }

    private ApiException duplicateFacultyNumber() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "FACULTY_NUMBER_ALREADY_EXISTS",
                "That faculty number is already assigned.");
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
