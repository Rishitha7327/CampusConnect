package com.campusconnect.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.campusconnect.academic.dto.FacultyDirectoryPageResponse;
import com.campusconnect.academic.dto.FacultyProfileResponse;
import com.campusconnect.academic.repository.FacultyDepartmentProjection;
import com.campusconnect.academic.repository.FacultyDesignationProjection;
import com.campusconnect.academic.repository.FacultyDirectoryProjection;
import com.campusconnect.academic.repository.FacultyDirectoryRepository;
import com.campusconnect.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

class FacultyDirectoryServiceTest {

    private final FacultyDirectoryRepository repository =
            org.mockito.Mockito.mock(FacultyDirectoryRepository.class);
    private final FacultyDirectoryService service = new FacultyDirectoryService(repository);

    @Test
    void listsFacultyWithNormalizedSearchDepartmentAndPagination() {
        FacultyDirectoryProjection faculty = faculty();
        FacultyDepartmentProjection department = department();
        when(repository.searchDirectory("ada", 7, null, true, PageRequest.of(1, 10)))
                .thenReturn(new PageImpl<>(List.of(faculty), PageRequest.of(1, 10), 11));
        when(repository.findDirectoryDepartments()).thenReturn(List.of(department));
        FacultyDesignationProjection professorDesignation = designation("Professor");
        when(repository.findDirectoryDesignations()).thenReturn(List.of(professorDesignation));

        FacultyDirectoryPageResponse response =
                service.listFaculty(1, 10, "  ada  ", 7, null, true);

        assertThat(response.faculty()).hasSize(1);
        assertThat(response.faculty().get(0).name()).isEqualTo("Ada Lovelace");
        assertThat(response.faculty().get(0).email()).isEqualTo("ada@example.test");
        assertThat(response.faculty().get(0).facultyNumber()).isEqualTo("F-52");
        assertThat(response.faculty().get(0).departmentName()).isEqualTo("Computing");
        assertThat(response.faculty().get(0).cabinAssigned()).isTrue();
        assertThat(response.faculty().get(0).cabinRoom()).isEqualTo("204");
        assertThat(response.faculty().get(0).cabinDescription()).isEqualTo("Next to the lab");
        assertThat(response.departments()).extracting("departmentName").containsExactly("Computing");
        assertThat(response.designations()).containsExactly("Professor");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(11);
        assertThat(response.totalPages()).isEqualTo(2);
        verify(repository).searchDirectory("ada", 7, null, true, PageRequest.of(1, 10));
    }

    @Test
    void treatsBlankSearchAsNoSearchTerm() {
        when(repository.searchDirectory(null, null, null, null, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));
        when(repository.findDirectoryDepartments()).thenReturn(List.of());
        when(repository.findDirectoryDesignations()).thenReturn(List.of());

        FacultyDirectoryPageResponse response =
                service.listFaculty(0, 20, "   ", null, null, null);

        assertThat(response.faculty()).isEmpty();
        assertThat(response.departments()).isEmpty();
        assertThat(response.designations()).isEmpty();
    }

    @Test
    void returnsFacultyProfileDetailsIncludingBiographyAndCabin() {
        FacultyDirectoryProjection faculty = faculty();
        when(repository.findListedFacultyById(52L)).thenReturn(Optional.of(faculty));

        FacultyProfileResponse response = service.getFacultyProfile(52L);

        assertThat(response.facultyId()).isEqualTo(52L);
        assertThat(response.name()).isEqualTo("Ada Lovelace");
        assertThat(response.email()).isEqualTo("ada@example.test");
        assertThat(response.designation()).isEqualTo("Professor");
        assertThat(response.qualification()).isEqualTo("PhD");
        assertThat(response.researchInterests()).isEqualTo("Computing");
        assertThat(response.biography()).isEqualTo("Faculty biography");
        assertThat(response.professionalExperience()).isEqualTo("Industry experience");
        assertThat(response.cabinBuilding()).isEqualTo("North Hall");
        assertThat(response.cabinFloor()).isEqualTo("2");
        assertThat(response.cabinRoom()).isEqualTo("204");
        assertThat(response.cabinAssigned()).isTrue();
        assertThat(response.cabinDescription()).isEqualTo("Next to the lab");
    }

    @Test
    void preservesCabinAssignmentWhenOptionalDirectionsAreMissing() {
        FacultyDirectoryProjection faculty = faculty();
        when(faculty.getCabinDescription()).thenReturn(null);
        when(repository.findListedFacultyById(52L)).thenReturn(Optional.of(faculty));

        FacultyProfileResponse response = service.getFacultyProfile(52L);

        assertThat(response.cabinAssigned()).isTrue();
        assertThat(response.cabinRoom()).isEqualTo("204");
        assertThat(response.cabinDescription()).isNull();
    }

    @Test
    void includesFacultyWithNoAssignedCabinWhenFilteredForUnassigned() {
        FacultyDirectoryProjection faculty = facultyWithoutCabin();
        when(repository.searchDirectory(null, null, null, false, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(faculty), PageRequest.of(0, 20), 1));
        when(repository.findDirectoryDepartments()).thenReturn(List.of());
        when(repository.findDirectoryDesignations()).thenReturn(List.of());

        FacultyDirectoryPageResponse response =
                service.listFaculty(0, 20, null, null, null, false);

        assertThat(response.faculty()).hasSize(1);
        assertThat(response.faculty().get(0).cabinAssigned()).isFalse();
        assertThat(response.faculty().get(0).cabinBuilding()).isNull();
        assertThat(response.faculty().get(0).cabinFloor()).isNull();
        assertThat(response.faculty().get(0).cabinRoom()).isNull();
        assertThat(response.faculty().get(0).cabinDescription()).isNull();
    }

    @Test
    void returnsProfileWhenCabinIsNotAssigned() {
        FacultyDirectoryProjection faculty = facultyWithoutCabin();
        when(repository.findListedFacultyById(52L))
                .thenReturn(Optional.of(faculty));

        FacultyProfileResponse response = service.getFacultyProfile(52L);

        assertThat(response.facultyId()).isEqualTo(52L);
        assertThat(response.cabinAssigned()).isFalse();
        assertThat(response.cabinBuilding()).isNull();
        assertThat(response.cabinFloor()).isNull();
        assertThat(response.cabinRoom()).isNull();
        assertThat(response.cabinDescription()).isNull();
    }

    @Test
    void reportsMissingInactiveOrUnlistedFacultyAsNotFound() {
        when(repository.findListedFacultyById(52L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getFacultyProfile(52L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("The faculty profile is not available in the directory.");
    }

    private FacultyDirectoryProjection faculty() {
        FacultyDirectoryProjection faculty =
                org.mockito.Mockito.mock(FacultyDirectoryProjection.class);
        when(faculty.getFacultyId()).thenReturn(52L);
        when(faculty.getName()).thenReturn("Ada Lovelace");
        when(faculty.getEmail()).thenReturn("ada@example.test");
        when(faculty.getFacultyNumber()).thenReturn("F-52");
        when(faculty.getProfilePicture()).thenReturn("/images/ada.png");
        when(faculty.getDesignation()).thenReturn("Professor");
        when(faculty.getDepartmentId()).thenReturn(7);
        when(faculty.getDepartmentName()).thenReturn("Computing");
        when(faculty.getQualification()).thenReturn("PhD");
        when(faculty.getResearchInterests()).thenReturn("Computing");
        when(faculty.getBiography()).thenReturn("Faculty biography");
        when(faculty.getProfessionalExperience()).thenReturn("Industry experience");
        when(faculty.getCabinAssigned()).thenReturn(1);
        when(faculty.getCabinBuilding()).thenReturn("North Hall");
        when(faculty.getCabinFloor()).thenReturn("2");
        when(faculty.getCabinRoom()).thenReturn("204");
        when(faculty.getCabinDescription()).thenReturn("Next to the lab");
        return faculty;
    }

    private FacultyDirectoryProjection facultyWithoutCabin() {
        FacultyDirectoryProjection faculty = faculty();
        when(faculty.getCabinBuilding()).thenReturn(null);
        when(faculty.getCabinFloor()).thenReturn(null);
        when(faculty.getCabinRoom()).thenReturn(null);
        when(faculty.getCabinDescription()).thenReturn(null);
        when(faculty.getCabinAssigned()).thenReturn(0);
        return faculty;
    }

    private FacultyDepartmentProjection department() {
        FacultyDepartmentProjection department =
                org.mockito.Mockito.mock(FacultyDepartmentProjection.class);
        when(department.getDepartmentId()).thenReturn(7);
        when(department.getDepartmentName()).thenReturn("Computing");
        return department;
    }

    private FacultyDesignationProjection designation(String value) {
        FacultyDesignationProjection designation =
                org.mockito.Mockito.mock(FacultyDesignationProjection.class);
        when(designation.getDesignation()).thenReturn(value);
        return designation;
    }
}
