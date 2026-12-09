package com.campusconnect.academic.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import com.campusconnect.academic.dto.DepartmentAdminRequest;
import com.campusconnect.academic.entity.Department;
import com.campusconnect.academic.repository.DepartmentRepository;
import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class DepartmentManagementServiceTest {

    private static final Long ADMIN_ID = 42L;
    private static final String ADMIN_EMAIL = "admin@example.test";
    private final DepartmentRepository repository = mock(DepartmentRepository.class);
    private final AuditPort auditPort = mock(AuditPort.class);
    private final DepartmentManagementService service =
            new DepartmentManagementService(repository, auditPort);

    @Test
    void createsNormalizedActiveDepartmentWithoutASeparateDataStore() {
        when(repository.findByCodeIgnoreCase("SCI")).thenReturn(Optional.empty());
        when(repository.findByNameIgnoreCase("Science")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(Department.class)))
                .thenAnswer(invocation -> saved(invocation.getArgument(0)));

        var response = service.createDepartment(
                new DepartmentAdminRequest(" sci ", " Science ", " "),
                ADMIN_ID,
                ADMIN_EMAIL,
                "ADMIN");

        ArgumentCaptor<Department> captor = ArgumentCaptor.forClass(Department.class);
        verify(repository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getCode()).isEqualTo("SCI");
        assertThat(captor.getValue().getName()).isEqualTo("Science");
        assertThat(captor.getValue().getDescription()).isNull();
        assertThat(response.active()).isTrue();
        verify(auditPort).record(any(AuditEvent.class));
    }

    @Test
    void rejectsDuplicateDepartmentCodeOrName() {
        Department existing = mock(Department.class);
        when(existing.getDepartmentId()).thenReturn(12);
        when(repository.findByCodeIgnoreCase("SCI")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.createDepartment(
                        new DepartmentAdminRequest("SCI", "Science", null),
                        ADMIN_ID,
                        ADMIN_EMAIL,
                        "ADMIN"))
                .isInstanceOf(ApiException.class)
                .satisfies(exception -> {
                    ApiException apiException = (ApiException) exception;
                    assertThat(apiException.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(apiException.getCode()).isEqualTo("DEPARTMENT_CONFLICT");
                });
    }

    @Test
    void updatesDepartmentDetailsAndChangesActivationWithoutDeletingIt() {
        Department department = new Department("SCI", "Science", null);
        when(repository.findById(7)).thenReturn(Optional.of(department));
        when(repository.findByCodeIgnoreCase("SCI")).thenReturn(Optional.empty());
        when(repository.findByNameIgnoreCase("Applied Science")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(Department.class)))
                .thenAnswer(invocation -> saved(invocation.getArgument(0)));

        var updated = service.updateDepartment(
                7,
                new DepartmentAdminRequest("sci", "Applied Science", "Updated"),
                ADMIN_ID,
                ADMIN_EMAIL,
                "ADMIN");
        var inactive = service.setDepartmentActive(7, false, ADMIN_ID, ADMIN_EMAIL, "ADMIN");

        assertThat(updated.code()).isEqualTo("SCI");
        assertThat(updated.name()).isEqualTo("Applied Science");
        assertThat(inactive.active()).isFalse();
        verify(repository, times(2)).saveAndFlush(department);
        ArgumentCaptor<AuditEvent> auditCaptor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(auditPort, times(2)).record(auditCaptor.capture());
        assertThat(auditCaptor.getAllValues())
                .extracting(AuditEvent::action)
                .containsExactly("DEPARTMENT_UPDATED", "DEPARTMENT_STATUS_CHANGED");
    }

    @Test
    void reportsMissingDepartmentAndDatabaseUniquenessRaces() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.setDepartmentActive(
                        99, true, ADMIN_ID, ADMIN_EMAIL, "ADMIN"))
                .isInstanceOf(ResourceNotFoundException.class)
                .extracting("code")
                .isEqualTo("DEPARTMENT_NOT_FOUND");

        when(repository.findByCodeIgnoreCase("SCI")).thenReturn(Optional.empty());
        when(repository.findByNameIgnoreCase("Science")).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(Department.class)))
                .thenThrow(new DataIntegrityViolationException("database detail"));
        assertThatThrownBy(() -> service.createDepartment(
                        new DepartmentAdminRequest("SCI", "Science", null),
                        ADMIN_ID,
                        ADMIN_EMAIL,
                        "ADMIN"))
                .isInstanceOf(ApiException.class)
                .extracting("code")
                .isEqualTo("DEPARTMENT_CONFLICT");
    }

    @Test
    void returnsAllDepartmentStatusesInRepositoryOrder() {
        Department active = mock(Department.class);
        when(active.getDepartmentId()).thenReturn(1);
        when(active.getCode()).thenReturn("SCI");
        when(active.getName()).thenReturn("Science");
        when(active.getDescription()).thenReturn(null);
        when(active.isActive()).thenReturn(true);
        Department inactive = mock(Department.class);
        when(inactive.getDepartmentId()).thenReturn(2);
        when(inactive.getCode()).thenReturn("ART");
        when(inactive.getName()).thenReturn("Arts");
        when(inactive.getDescription()).thenReturn(null);
        when(inactive.isActive()).thenReturn(false);
        when(repository.findAllByOrderByNameAscDepartmentIdAsc())
                .thenReturn(List.of(inactive, active));

        assertThat(service.listDepartments())
                .extracting(response -> response.active())
                .containsExactly(false, true);
    }

    private Department saved(Department department) {
        ReflectionTestUtils.setField(department, "departmentId", 7);
        return department;
    }
}
