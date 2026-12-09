package com.campusconnect.auth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.Generated;
import org.junit.jupiter.api.Test;

class AdminProfileEntityMappingTest {

    @Test
    void mapsAdminProfileColumnsAndUniqueAdministratorNumber() throws NoSuchFieldException {
        assertThat(AdminProfile.class.isAnnotationPresent(Entity.class)).isTrue();
        Table table = AdminProfile.class.getAnnotation(Table.class);
        assertThat(table.name()).isEqualTo("admin_profiles");
        assertThat(table.uniqueConstraints())
                .extracting(UniqueConstraint::name)
                .contains("uq_admin_profiles_number");

        assertColumn("userId", "user_id", false, 0, Long.class);
        assertColumn("roleId", "role_id", false, 0, Byte.class);
        assertColumn("administratorNumber", "administrator_number", false, 30, String.class);
        assertColumn("designation", "designation", false, 100, String.class);
        assertColumn("createdAt", "created_at", false, 0, Instant.class);
        assertColumn("updatedAt", "updated_at", false, 0, Instant.class);
        assertThat(field("userId").getAnnotation(Id.class)).isNotNull();
        assertThat(field("roleId").getAnnotation(Generated.class)).isNotNull();
    }

    private static void assertColumn(
            String fieldName,
            String columnName,
            boolean nullable,
            int length,
            Class<?> type) throws NoSuchFieldException {
        Field field = field(fieldName);
        Column column = field.getAnnotation(Column.class);

        assertThat(column).as(fieldName).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        if (length > 0) {
            assertThat(column.length()).isEqualTo(length);
        }
        assertThat(field.getType()).isEqualTo(type);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return AdminProfile.class.getDeclaredField(name);
    }
}
