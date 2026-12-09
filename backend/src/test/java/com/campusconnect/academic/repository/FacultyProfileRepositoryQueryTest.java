package com.campusconnect.academic.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import com.campusconnect.academic.entity.FacultyProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

class FacultyProfileRepositoryQueryTest {

    @Test
    void selectsOnlyActiveFacultyWithoutProfilesForProvisioning() throws NoSuchMethodException {
        Query query = query("findApprovedFacultyWithoutProfile",
                String.class,
                org.springframework.data.domain.Pageable.class);

        assertThat(query.nativeQuery()).isTrue();
        assertThat(query.value()).contains(
                "from users u",
                "join roles r",
                "join account_statuses ast",
                "left join faculty_profiles fp",
                "r.code = 'FACULTY'",
                "ast.code = 'ACTIVE'",
                "fp.user_id is null",
                "locate(lower(:search), lower(u.name))",
                "locate(lower(:search), lower(u.email))");
        assertThat(query.countQuery()).contains("count(*)", "fp.user_id is null");
    }

    @Test
    void searchesProvisionedProfilesByNameEmailAndFacultyNumber() throws NoSuchMethodException {
        Query query = query("findApprovedProfiles",
                String.class,
                org.springframework.data.domain.Pageable.class);

        assertThat(query.value()).contains(
                "locate(lower(:search), lower(u.name))",
                "locate(lower(:search), lower(u.email))",
                "locate(lower(:search), lower(fp.faculty_number))",
                "fp.is_active");
        assertThat(query.countQuery()).contains("lower(fp.faculty_number)");
    }

    @Test
    void distinguishesExistingDepartmentsFromActiveProvisioningOptions()
            throws NoSuchMethodException {
        Query activeDepartments = query("findActiveDepartments");
        Query countActive = query("countActiveDepartmentsById", Integer.class);
        Query countExisting = query("countDepartmentsById", Integer.class);

        assertThat(activeDepartments.value()).contains("where d.is_active = 1");
        assertThat(countActive.value()).contains(
                "d.department_id = :departmentId", "d.is_active = 1");
        assertThat(countExisting.value())
                .contains("from departments d", "d.department_id = :departmentId")
                .doesNotContain("is_active");
    }

    @Test
    void queriesExistingProfilesAndActiveDepartmentsUsingSchemaColumns()
            throws NoSuchMethodException {
        Query details = query("findDetailsByUserId", Long.class);
        Query departments = query("findActiveDepartments");

        assertThat(details.value()).contains(
                "fp.user_id as userId",
                "fp.faculty_number as facultyNumber",
                "fp.department_id as departmentId",
                "fp.designation as designation",
                "fp.qualification as qualification",
                "fp.research_interests as researchInterests",
                "fp.bio as biography",
                "fp.professional_experience as professionalExperience",
                "fp.joined_on as joinedOn",
                "fp.is_listed_in_directory",
                "u.phone as phone",
                "fc.building as cabinBuilding",
                "cast(fp.is_active as unsigned) as active",
                "faculty_profile_pictures",
                "where fp.user_id = :userId");
        assertThat(departments.value()).contains(
                "from departments",
                "department_id",
                "code",
                "name",
                "is_active = 1");
    }

    @Test
    void mapsTheExistingProfilePrimaryKeyAndUniqueFacultyNumber() throws NoSuchFieldException {
        Table table = FacultyProfile.class.getAnnotation(Table.class);
        Column userId = FacultyProfile.class.getDeclaredField("userId").getAnnotation(Column.class);
        assertThat(table.name()).isEqualTo("faculty_profiles");
        assertThat(FacultyProfile.class.getDeclaredField("userId").getAnnotation(Id.class))
                .isNotNull();
        assertThat(userId.name()).isEqualTo("user_id");
        assertThat(table.uniqueConstraints())
                .anySatisfy(constraint -> {
                    assertThat(constraint.name()).isEqualTo("uq_faculty_profiles_number");
                    assertThat(constraint.columnNames()).containsExactly("faculty_number");
                });
    }

    private Query query(String methodName, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Method method = FacultyProfileRepository.class.getMethod(methodName, parameterTypes);
        return method.getAnnotation(Query.class);
    }
}
