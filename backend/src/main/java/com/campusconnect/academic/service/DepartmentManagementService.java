package com.campusconnect.academic.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Locale;

import com.campusconnect.academic.dto.DepartmentAdminRequest;
import com.campusconnect.academic.dto.DepartmentAdminResponse;
import com.campusconnect.academic.entity.Department;
import com.campusconnect.academic.repository.DepartmentRepository;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentManagementService {

    private final DepartmentRepository departmentRepository;
    private final AuditPort auditPort;

    public DepartmentManagementService(
            DepartmentRepository departmentRepository, AuditPort auditPort) {
        this.departmentRepository = Objects.requireNonNull(
                departmentRepository, "departmentRepository must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
    }

    @Transactional(readOnly = true)
    public List<DepartmentAdminResponse> listDepartments() {
        return departmentRepository.findAllByOrderByNameAscDepartmentIdAsc().stream()
                .map(DepartmentAdminResponse::from)
                .toList();
    }

    @Transactional
    public DepartmentAdminResponse createDepartment(
            DepartmentAdminRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Department department = new Department(
                normalizeCode(request.code()),
                normalizeRequired(request.name()),
                normalizeOptional(request.description()));
        ensureUnique(department.getCode(), department.getName(), null);
        Department saved = save(department);
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                "DEPARTMENT_CREATED",
                "DEPARTMENT",
                saved.getDepartmentId().toString(),
                null,
                Map.of(
                        "code", saved.getCode(),
                        "name", saved.getName(),
                        "active", saved.isActive()),
                null,
                null));
        return DepartmentAdminResponse.from(saved);
    }

    @Transactional
    public DepartmentAdminResponse updateDepartment(
            Integer departmentId,
            DepartmentAdminRequest request,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Department department = findDepartment(departmentId);
        Map<String, Object> oldValues = Map.of(
                "code", department.getCode(),
                "name", department.getName(),
                "active", department.isActive());
        String code = normalizeCode(request.code());
        String name = normalizeRequired(request.name());
        ensureUnique(code, name, departmentId);
        department.updateDetails(code, name, normalizeOptional(request.description()));
        Department saved = save(department);
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                true,
                "DEPARTMENT_UPDATED",
                "DEPARTMENT",
                saved.getDepartmentId().toString(),
                oldValues,
                Map.of(
                        "code", saved.getCode(),
                        "name", saved.getName(),
                        "active", saved.isActive()),
                null,
                null));
        return DepartmentAdminResponse.from(saved);
    }

    @Transactional
    public DepartmentAdminResponse setDepartmentActive(
            Integer departmentId,
            boolean active,
            Long actorId,
            String actorEmail,
            String actorRole) {
        Department department = findDepartment(departmentId);
        if (department.isActive() != active) {
            boolean previousActive = department.isActive();
            department.setActive(active);
            Department saved = save(department);
            auditPort.record(new AuditEvent(
                    Objects.requireNonNull(actorId, "actorId must not be null"),
                    actorEmail,
                    actorRole,
                    true,
                    "DEPARTMENT_STATUS_CHANGED",
                    "DEPARTMENT",
                    saved.getDepartmentId().toString(),
                    Map.of("active", previousActive),
                    Map.of("active", saved.isActive()),
                    null,
                    null));
        }
        return DepartmentAdminResponse.from(department);
    }

    private Department findDepartment(Integer departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "DEPARTMENT_NOT_FOUND", "The department was not found."));
    }

    private void ensureUnique(String code, String name, Integer excludedDepartmentId) {
        boolean duplicateCode = departmentRepository.findByCodeIgnoreCase(code)
                .filter(department -> !Objects.equals(
                        department.getDepartmentId(), excludedDepartmentId))
                .isPresent();
        boolean duplicateName = departmentRepository.findByNameIgnoreCase(name)
                .filter(department -> !Objects.equals(
                        department.getDepartmentId(), excludedDepartmentId))
                .isPresent();
        if (duplicateCode || duplicateName) {
            throw departmentConflict();
        }
    }

    private Department save(Department department) {
        try {
            return departmentRepository.saveAndFlush(department);
        } catch (DataIntegrityViolationException exception) {
            throw departmentConflict();
        }
    }

    private ApiException departmentConflict() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "DEPARTMENT_CONFLICT",
                "A department with that code or name already exists.");
    }

    private String normalizeCode(String value) {
        return normalizeRequired(value).toUpperCase(Locale.ROOT);
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
