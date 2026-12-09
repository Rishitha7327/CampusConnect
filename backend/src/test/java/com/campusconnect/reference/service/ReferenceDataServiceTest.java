package com.campusconnect.reference.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.campusconnect.reference.dto.ReferenceDataDto;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.reference.repository.EnumReferenceDataRepository;
import org.junit.jupiter.api.Test;

class ReferenceDataServiceTest {

    private final ReferenceDataService service =
            new ReferenceDataService(new EnumReferenceDataRepository());

    @Test
    void readsImmutableEnumValuesAndMapsTheirMetadata() {
        assertThat(service.findAll(Role.class)).containsExactly(
                new ReferenceDataDto(1, "ADMIN", "Administrator", "Full administrative access", 10, true),
                new ReferenceDataDto(2, "FACULTY", "Faculty", "Teaching staff", 20, true),
                new ReferenceDataDto(3, "STUDENT", "Student", "Enrolled student", 30, true));
        assertThat(service.findById(Role.class, 2))
                .contains(new ReferenceDataDto(2, "FACULTY", "Faculty", "Teaching staff", 20, true));
        assertThat(service.findById(Role.class, 99)).isEmpty();
    }
}
