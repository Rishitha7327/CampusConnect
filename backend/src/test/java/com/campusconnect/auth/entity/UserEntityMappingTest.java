package com.campusconnect.auth.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Arrays;

import com.campusconnect.reference.converter.ReferenceIdConverters;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;

class UserEntityMappingTest {

    @Test
    void mapsTheUsersTableColumnsAndConstraints() throws NoSuchFieldException {
        assertThat(User.class.isAnnotationPresent(Entity.class)).isTrue();

        Table table = User.class.getAnnotation(Table.class);
        assertThat(table.name()).isEqualTo("users");
        assertThat(Arrays.stream(table.uniqueConstraints())
                .map(constraint -> constraint.name()))
                .contains("uq_users_email", "uq_users_user_role");
        assertThat(Arrays.stream(table.indexes())
                .map(Index::name))
                .contains(
                        "ix_users_role_status",
                        "ix_users_status",
                        "ix_users_name",
                        "ix_users_status_changed_by");

        assertColumn("userId", "user_id", false, 0, Long.class);
        assertColumn("name", "name", false, 150, String.class);
        assertColumn("email", "email", false, 255, String.class);
        assertColumn("passwordHash", "password_hash", false, 255, String.class);
        assertColumn("phone", "phone", true, 20, String.class);
        assertColumn("dateOfBirth", "date_of_birth", true, 0, LocalDate.class);
        assertColumn("address", "address", true, 500, String.class);
        assertColumn("role", "role_id", false, 0, Role.class);
        assertColumn("accountStatus", "account_status_id", false, 0, AccountStatus.class);
        assertColumn("profilePicture", "profile_picture", true, 512, String.class);
        assertColumn("emailVerifiedAt", "email_verified_at", true, 0, LocalDateTime.class);
        assertColumn("lastLoginAt", "last_login_at", true, 0, LocalDateTime.class);
        assertColumn("statusReason", "status_reason", true, 500, String.class);
        assertColumn("statusChangedAt", "status_changed_at", true, 0, LocalDateTime.class);
        assertColumn("statusChangedBy", "status_changed_by", true, 0, Long.class);
        assertColumn("createdAt", "created_at", false, 0, Instant.class);
        assertColumn("updatedAt", "updated_at", false, 0, Instant.class);

        assertThat(field("userId").getAnnotation(Id.class)).isNotNull();
        assertThat(field("userId").getAnnotation(GeneratedValue.class).strategy())
                .isEqualTo(GenerationType.IDENTITY);
        assertThat(field("createdAt").getAnnotation(Column.class).insertable()).isFalse();
        assertThat(field("updatedAt").getAnnotation(Column.class).insertable()).isFalse();
        assertThat(field("updatedAt").getAnnotation(Column.class).updatable()).isFalse();
    }

    @Test
    void mapsRoleAndAccountStatusThroughTheirExplicitIdConverters() throws NoSuchFieldException {
        Convert roleConvert = field("role").getAnnotation(Convert.class);
        Convert statusConvert = field("accountStatus").getAnnotation(Convert.class);

        assertThat(roleConvert.converter()).isEqualTo(ReferenceIdConverters.RoleConverter.class);
        assertThat(statusConvert.converter())
                .isEqualTo(ReferenceIdConverters.AccountStatusConverter.class);
        assertThat(new ReferenceIdConverters.RoleConverter()
                .convertToDatabaseColumn(Role.FACULTY)).isEqualTo((byte) 2);
        assertThat(new ReferenceIdConverters.AccountStatusConverter()
                .convertToDatabaseColumn(AccountStatus.ACTIVE)).isEqualTo((byte) 2);
    }

    @Test
    void constructorRequiresHashedPasswordAndBackendSelectedReferenceValues() {
        User user = new User("A Student", "student@example.test", "$argon2id$hash",
                Role.STUDENT, AccountStatus.PENDING);

        assertThat(user.getName()).isEqualTo("A Student");
        assertThat(user.getEmail()).isEqualTo("student@example.test");
        assertThat(user.getPasswordHash()).isEqualTo("$argon2id$hash");
        assertThat(user.getRole()).isEqualTo(Role.STUDENT);
        assertThat(user.getAccountStatus()).isEqualTo(AccountStatus.PENDING);
        assertThat(user.getUserId()).isNull();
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
        return User.class.getDeclaredField(name);
    }
}
