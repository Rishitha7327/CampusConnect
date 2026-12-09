package com.campusconnect.profile.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.time.Year;

import com.campusconnect.auth.port.profile.StudentAccountProfilePort;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.profile.dto.AdminStudentDetailsResponse;
import com.campusconnect.profile.dto.AdminStudentPageResponse;
import com.campusconnect.profile.dto.AdminStudentSummaryResponse;
import com.campusconnect.profile.dto.AdminStudentUpdateRequest;
import com.campusconnect.profile.dto.StudentAcademicProfileProvisionRequest;
import com.campusconnect.profile.dto.StudentAcademicProgramOptionResponse;
import com.campusconnect.profile.dto.StudentProfileResponse;
import com.campusconnect.profile.dto.UpdateStudentProfileRequest;
import com.campusconnect.profile.entity.StudentProfile;
import com.campusconnect.profile.repository.StudentProfileRepository;
import com.campusconnect.reference.enums.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminStudentService {

    private final StudentProfileRepository studentProfileRepository;
    private final StudentProfileService studentProfileService;
    private final AuditPort auditPort;
    private final StudentAccountProfilePort studentAccountProfilePort;

    public AdminStudentService(
            StudentProfileRepository studentProfileRepository,
            StudentProfileService studentProfileService,
            AuditPort auditPort,
            StudentAccountProfilePort studentAccountProfilePort) {
        this.studentProfileRepository = Objects.requireNonNull(
                studentProfileRepository, "studentProfileRepository must not be null");
        this.studentProfileService = Objects.requireNonNull(
                studentProfileService, "studentProfileService must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.studentAccountProfilePort = Objects.requireNonNull(
                studentAccountProfilePort, "studentAccountProfilePort must not be null");
    }

    @Transactional(readOnly = true)
    public AdminStudentPageResponse listStudents(
            int page,
            int size,
            AccountStatus accountStatus,
            Integer departmentId,
            Integer admissionYear,
            String search) {
        String normalizedSearch = normalizeOptional(search);
        Page<AdminStudentSummaryResponse> students =
                studentProfileRepository.searchAdminStudents(
                                accountStatus == null ? null : accountStatus.name(),
                                departmentId,
                                admissionYear,
                                normalizedSearch,
                                PageRequest.of(page, size))
                        .map(AdminStudentSummaryResponse::from);
        return new AdminStudentPageResponse(
                students.getContent(),
                students.getNumber(),
                students.getSize(),
                students.getTotalElements(),
                students.getTotalPages());
    }

    @Transactional(readOnly = true)
    public AdminStudentDetailsResponse getStudent(Long userId) {
        return new AdminStudentDetailsResponse(
                userId, studentProfileService.getProfile(userId));
    }

    @Transactional(readOnly = true)
    public List<StudentAcademicProgramOptionResponse> listActiveProgramsByDepartment(
            Integer departmentId) {
        return studentProfileRepository.findActiveProgramsByDepartmentId(departmentId).stream()
                .map(StudentAcademicProgramOptionResponse::from)
                .toList();
    }

    @Transactional
    public AdminStudentDetailsResponse updatePersonalDetails(
            Long userId,
            AdminStudentUpdateRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Objects.requireNonNull(request, "request must not be null");
        StudentProfileResponse current = studentProfileService.getProfile(userId);
        String fullName = request.fullName().trim();
        String phone = normalizeOptional(request.phone());
        String address = normalizeOptional(request.address());
        List<String> changedFields = changedFields(
                current, fullName, phone, request.dateOfBirth(), address);
        if (changedFields.isEmpty()) {
            return new AdminStudentDetailsResponse(userId, current);
        }

        StudentProfileResponse updated = studentProfileService.updateProfile(
                userId,
                new UpdateStudentProfileRequest(
                        fullName,
                        phone,
                        request.dateOfBirth(),
                        address,
                        current.profilePicture()));
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                "STUDENT_PERSONAL_DETAILS_UPDATED",
                "STUDENT_PROFILE",
                userId.toString(),
                null,
                Map.of("changedFields", changedFields),
                null,
                null));
        return new AdminStudentDetailsResponse(userId, updated);
    }

    @Transactional
    public AdminStudentDetailsResponse provisionAcademicProfile(
            Long userId,
            StudentAcademicProfileProvisionRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Objects.requireNonNull(request, "request must not be null");
        studentAccountProfilePort.lockStudentUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "STUDENT_ACCOUNT_NOT_FOUND", "The student account was not found."));

        String studentNumber = request.studentNumber().trim();
        Year admissionYear = Year.of(request.admissionYear());
        var existingProfile = studentProfileRepository.findById(userId);
        if (existingProfile.isPresent()) {
            StudentProfile profile = existingProfile.get();
            if (profile.getStudentNumber().equals(studentNumber)
                    && profile.getDepartmentId().equals(request.departmentId())
                    && profile.getProgramId().equals(request.programId())
                    && profile.getCurrentSemesterNumber().intValue() == request.currentSemesterNumber()
                    && profile.getAdmissionYear().equals(admissionYear)) {
                return new AdminStudentDetailsResponse(userId, studentProfileService.getProfile(userId));
            }
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "STUDENT_PROFILE_ALREADY_PROVISIONED",
                    "The student's academic profile is already provisioned and was not changed.");
        }

        if (studentProfileRepository.countActiveDepartmentProgram(
                        request.departmentId(), request.programId())
                == 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_STUDENT_ACADEMIC_ASSIGNMENT",
                    "The selected department and program must be active and belong together.");
        }
        if (studentProfileRepository.existsByStudentNumber(studentNumber)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "STUDENT_NUMBER_ALREADY_ASSIGNED",
                    "The student number is already assigned to another student.");
        }

        studentProfileRepository.saveAndFlush(new StudentProfile(
                userId,
                studentNumber,
                request.departmentId(),
                request.programId(),
                request.currentSemesterNumber(),
                admissionYear));
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                "STUDENT_ACADEMIC_PROFILE_PROVISIONED",
                "STUDENT_PROFILE",
                userId.toString(),
                null,
                Map.of("changedFields", List.of(
                        "studentNumber",
                        "departmentId",
                        "programId",
                        "currentSemesterNumber",
                        "admissionYear")),
                null,
                null));
        return new AdminStudentDetailsResponse(userId, studentProfileService.getProfile(userId));
    }

    private List<String> changedFields(
            StudentProfileResponse current,
            String fullName,
            String phone,
            java.time.LocalDate dateOfBirth,
            String address) {
        List<String> fields = new ArrayList<>();
        if (!Objects.equals(current.fullName(), fullName)) {
            fields.add("fullName");
        }
        if (!Objects.equals(current.phone(), phone)) {
            fields.add("phone");
        }
        if (!Objects.equals(current.dateOfBirth(),
                dateOfBirth == null ? null : dateOfBirth.toString())) {
            fields.add("dateOfBirth");
        }
        if (!Objects.equals(current.address(), address)) {
            fields.add("address");
        }
        return List.copyOf(fields);
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
