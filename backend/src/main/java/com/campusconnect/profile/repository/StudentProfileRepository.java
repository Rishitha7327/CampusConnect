package com.campusconnect.profile.repository;

import java.util.List;
import java.util.Optional;

import com.campusconnect.profile.entity.StudentProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    boolean existsByStudentNumber(String studentNumber);

    @Query(value = """
            select
                cast(p.program_id as signed) as programId,
                p.name as name,
                p.code as code
            from programs p
            join departments d on d.department_id = p.department_id
            where p.department_id = :departmentId
              and d.is_active = 1
              and p.is_active = 1
            order by p.name, p.program_id
            """, nativeQuery = true)
    List<StudentProgramOptionProjection> findActiveProgramsByDepartmentId(
            @Param("departmentId") Integer departmentId);

    @Query(value = """
            select count(*)
            from departments d
            join programs p on p.department_id = d.department_id
            where d.department_id = :departmentId
              and p.program_id = :programId
              and d.is_active = 1
              and p.is_active = 1
            """, nativeQuery = true)
    long countActiveDepartmentProgram(
            @Param("departmentId") Integer departmentId,
            @Param("programId") Integer programId);

    @Query(value = """
            select
                sp.student_number as studentNumber,
                d.name as departmentName,
                d.code as departmentCode,
                p.name as programName,
                p.code as programCode,
                pl.name as programLevel,
                cast(sp.current_semester_no as signed) as currentSemesterNumber,
                cs.name as sectionName,
                cast(sp.admission_year as char) as admissionYear,
                sem.name as semesterName,
                tt.name as termTypeName,
                ay.label as academicYearLabel
            from student_profiles sp
            join departments d on d.department_id = sp.department_id
            join programs p on p.program_id = sp.program_id
                and p.department_id = sp.department_id
            join program_levels pl on pl.program_level_id = p.program_level_id
            left join class_sections cs on cs.section_id = sp.section_id
                and cs.program_id = sp.program_id
            left join semesters sem on sem.semester_id = cs.semester_id
            left join term_types tt on tt.term_type_id = sem.term_type_id
            left join academic_years ay on ay.academic_year_id = sem.academic_year_id
            where sp.user_id = :userId
            """, nativeQuery = true)
    Optional<StudentAcademicDetailsProjection> findAcademicDetailsByUserId(
            @Param("userId") Long userId);

    @Query(
            value = """
                    select
                        u.user_id as userId,
                        u.name as fullName,
                        u.email as email,
                        u.phone as phone,
                        ast.code as accountStatus,
                        u.email_verified_at as emailVerifiedAt,
                        u.created_at as registeredAt,
                        sp.student_number as studentNumber,
                        cast(sp.department_id as signed) as departmentId,
                        d.name as departmentName,
                        d.code as departmentCode,
                        p.name as programName,
                        cast(sp.current_semester_no as signed) as currentSemesterNumber,
                        cs.name as sectionName,
                        cast(sp.admission_year as char) as admissionYear
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    left join student_profiles sp on sp.user_id = u.user_id
                    left join departments d on d.department_id = sp.department_id
                    left join programs p
                      on p.program_id = sp.program_id
                     and p.department_id = sp.department_id
                    left join class_sections cs
                      on cs.section_id = sp.section_id
                     and cs.program_id = sp.program_id
                    where r.code = 'STUDENT'
                      and (:accountStatus is null or ast.code = :accountStatus)
                      and (:departmentId is null
                           or sp.department_id = :departmentId)
                      and (:admissionYear is null
                           or sp.admission_year = :admissionYear)
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0
                           or locate(lower(:search), lower(sp.student_number)) > 0)
                    order by u.created_at desc, u.user_id desc
                    """,
            countQuery = """
                    select count(*)
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    left join student_profiles sp on sp.user_id = u.user_id
                    where r.code = 'STUDENT'
                      and (:accountStatus is null or ast.code = :accountStatus)
                      and (:departmentId is null
                           or sp.department_id = :departmentId)
                      and (:admissionYear is null
                           or sp.admission_year = :admissionYear)
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0
                           or locate(lower(:search), lower(sp.student_number)) > 0)
                    """,
            nativeQuery = true)
    Page<AdminStudentSummaryProjection> searchAdminStudents(
            @Param("accountStatus") String accountStatus,
            @Param("departmentId") Integer departmentId,
            @Param("admissionYear") Integer admissionYear,
            @Param("search") String search,
            Pageable pageable);
}
