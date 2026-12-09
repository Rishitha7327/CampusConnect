package com.campusconnect.academic.service;

import java.util.Objects;

import com.campusconnect.academic.dto.FacultyDepartmentResponse;
import com.campusconnect.academic.dto.FacultyDirectoryCardResponse;
import com.campusconnect.academic.dto.FacultyDirectoryPageResponse;
import com.campusconnect.academic.dto.FacultyProfileResponse;
import com.campusconnect.academic.repository.FacultyDirectoryRepository;
import com.campusconnect.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FacultyDirectoryService {

    private final FacultyDirectoryRepository facultyDirectoryRepository;

    public FacultyDirectoryService(FacultyDirectoryRepository facultyDirectoryRepository) {
        this.facultyDirectoryRepository = Objects.requireNonNull(
                facultyDirectoryRepository, "facultyDirectoryRepository must not be null");
    }

    @Transactional(readOnly = true)
    public FacultyDirectoryPageResponse listFaculty(
            int page,
            int size,
            String search,
            Integer departmentId,
            String designation,
            Boolean hasCabin) {
        String normalizedSearch = search == null || search.isBlank() ? null : search.trim();
        String normalizedDesignation = designation == null || designation.isBlank()
                ? null
                : designation.trim();
        Page<FacultyDirectoryCardResponse> facultyPage = facultyDirectoryRepository.searchDirectory(
                        normalizedSearch,
                        departmentId,
                        normalizedDesignation,
                        hasCabin,
                        PageRequest.of(page, size))
                .map(FacultyDirectoryCardResponse::from);
        return new FacultyDirectoryPageResponse(
                facultyPage.getContent(),
                facultyDirectoryRepository.findDirectoryDepartments().stream()
                        .map(FacultyDepartmentResponse::from)
                        .toList(),
                facultyDirectoryRepository.findDirectoryDesignations().stream()
                        .map(projection -> projection.getDesignation())
                        .toList(),
                facultyPage.getNumber(),
                facultyPage.getSize(),
                facultyPage.getTotalElements(),
                facultyPage.getTotalPages());
    }

    @Transactional(readOnly = true)
    public FacultyProfileResponse getFacultyProfile(Long facultyId) {
        return FacultyProfileResponse.from(facultyDirectoryRepository.findListedFacultyById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "FACULTY_NOT_FOUND",
                        "The faculty profile is not available in the directory.")));
    }
}
