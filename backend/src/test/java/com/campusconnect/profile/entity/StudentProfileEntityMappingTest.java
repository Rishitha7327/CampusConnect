package com.campusconnect.profile.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Instant;
import java.time.Year;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Generated;
import org.junit.jupiter.api.Test;

class StudentProfileEntityMappingTest {

    @Test
    void mapsExistingStudentProfileColumns() throws NoSuchFieldException {
        assertThat(StudentProfile.class.isAnnotationPresent(Entity.class)).isTrue();
        assertThat(StudentProfile.class.getAnnotation(Table.class).name())
                .isEqualTo("student_profiles");

        assertColumn("userId", "user_id", false, 0, Long.class);
        assertColumn("roleId", "role_id", false, 0, Byte.class);
        assertColumn("studentNumber", "student_number", false, 30, String.class);
        assertColumn("departmentId", "department_id", false, 0, Integer.class);
        assertColumn("programId", "program_id", false, 0, Integer.class);
        assertColumn("currentSemesterNumber", "current_semester_no", false, 0, Byte.class);
        assertColumn("sectionId", "section_id", true, 0, Integer.class);
        assertColumn("admissionYear", "admission_year", false, 0, Year.class);
        assertColumn("createdAt", "created_at", false, 0, Instant.class);
        assertColumn("updatedAt", "updated_at", false, 0, Instant.class);

        assertThat(field("userId").getAnnotation(Id.class)).isNotNull();
        assertThat(field("roleId").getAnnotation(Generated.class)).isNotNull();
        assertThat(field("admissionYear").getAnnotation(Convert.class).converter())
                .isEqualTo(YearAttributeConverter.class);
    }

    @Test
    void convertsAdmissionYearToExistingMysqlYearValue() {
        YearAttributeConverter converter = new YearAttributeConverter();

        assertThat(converter.convertToDatabaseColumn(Year.of(2026))).isEqualTo(2026);
        assertThat(converter.convertToEntityAttribute(2026)).isEqualTo(Year.of(2026));
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    private static void assertColumn(
            String fieldName,
            String columnName,
            boolean nullable,
            int length,
            Class<?> type) throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);

        assertThat(column).as(fieldName).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        if (length > 0) {
            assertThat(column.length()).isEqualTo(length);
        }
        assertThat(field(fieldName).getType()).isEqualTo(type);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return StudentProfile.class.getDeclaredField(name);
    }
}
