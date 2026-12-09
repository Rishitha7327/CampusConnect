package com.campusconnect.academic.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

class FacultyDirectoryRepositoryQueryTest {

    @Test
    void searchesTheExistingActiveListedFacultyView() throws NoSuchMethodException {
        Query query = query("searchDirectory", String.class, Integer.class, String.class, Boolean.class,
                org.springframework.data.domain.Pageable.class);

        assertThat(query.nativeQuery()).isTrue();
        assertThat(query.value()).contains(
                "from v_faculty_directory v",
                "v.faculty_number as facultyNumber",
                "locate(lower(:search), lower(v.faculty_name))",
                "v.department_id = :departmentId",
                "v.designation = :designation",
                ":hasCabin is null",
                "v.cabin_room is not null",
                "v.cabin_room is null",
                "cast(case when fp.cabin_id is null then 0 else 1 end as signed) as cabinAssigned",
                "left join faculty_cabins fc on fc.cabin_id = fp.cabin_id",
                "fc.description as cabinDescription");
        assertThat(query.value()).contains("where fp.is_active = 1");
        assertThat(FacultyDirectoryProjection.class.getMethod("getCabinAssigned").getReturnType())
                .isEqualTo(Number.class);
        assertThat(query.countQuery()).contains("from v_faculty_directory v");
        assertThat(query.countQuery()).contains("active_fp.is_active = 1");
        assertThat(query.countQuery()).contains(":hasCabin");
        assertThat(query.countQuery()).contains("v.designation = :designation");
        assertThat(query.value()).doesNotContain("password_hash", "account_status_id");
    }

    @Test
    void retrievesDetailsAndDepartmentFiltersOnlyFromTheExistingDirectoryView()
            throws NoSuchMethodException {
        Query profileQuery = query("findListedFacultyById", Long.class);
        Query departmentQuery = query("findDirectoryDepartments");
        Query designationQuery = query("findDirectoryDesignations");

        assertThat(profileQuery.value())
                .contains(
                        "from v_faculty_directory v",
                        "left join faculty_cabins fc on fc.cabin_id = fp.cabin_id",
                        "cast(case when fp.cabin_id is null then 0 else 1 end as signed) as cabinAssigned",
                        "fc.description as cabinDescription",
                        "where v.faculty_user_id = :facultyId");
        assertThat(departmentQuery.value())
                .contains("select distinct", "from v_faculty_directory v");
        assertThat(profileQuery.value()).contains("fp.professional_experience as professionalExperience");
        assertThat(designationQuery.value()).contains("select distinct v.designation");
    }

    private Query query(String methodName, Class<?>... parameterTypes) throws NoSuchMethodException {
        Method method = FacultyDirectoryRepository.class.getMethod(methodName, parameterTypes);
        return method.getAnnotation(Query.class);
    }
}
