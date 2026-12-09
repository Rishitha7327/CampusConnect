package com.campusconnect.academic.repository;

import java.util.List;
import java.util.Optional;

import com.campusconnect.academic.entity.FacultyProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FacultyProfileRepository extends JpaRepository<FacultyProfile, Long> {

    boolean existsByFacultyNumber(String facultyNumber);

    boolean existsByFacultyNumberAndUserIdNot(String facultyNumber, Long userId);

    @Query(
            value = """
                    select u.user_id as userId, u.name as name, u.email as email,
                           u.phone as phone
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    left join faculty_profiles fp on fp.user_id = u.user_id
                    where r.code = 'FACULTY'
                      and ast.code = 'ACTIVE'
                      and u.email_verified_at is not null
                      and fp.user_id is null
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0)
                    order by u.name, u.user_id
                    """,
            countQuery = """
                    select count(*)
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    left join faculty_profiles fp on fp.user_id = u.user_id
                    where r.code = 'FACULTY'
                      and ast.code = 'ACTIVE'
                      and u.email_verified_at is not null
                      and fp.user_id is null
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0)
                    """,
            nativeQuery = true)
    Page<FacultyProfileCandidateProjection> findApprovedFacultyWithoutProfile(
            @Param("search") String search, Pageable pageable);

    @Query(
            value = """
                    select
                        fp.user_id as userId,
                        u.name as name,
                        u.email as email,
                        u.phone as phone,
                        fp.faculty_number as facultyNumber,
                        fp.department_id as departmentId,
                        d.code as departmentCode,
                        d.name as departmentName,
                        fp.designation as designation,
                        fp.qualification as qualification,
                        fp.research_interests as researchInterests,
                        fp.bio as biography,
                        fp.professional_experience as professionalExperience,
                        case when exists (
                            select 1 from faculty_profile_pictures fpp
                            where fpp.user_id = fp.user_id
                        ) then concat('/api/v1/student/faculty/', fp.user_id, '/picture')
                        else u.profile_picture end as profilePicture,
                        fp.joined_on as joinedOn,
                        cast(fp.is_listed_in_directory as unsigned) as listedInDirectory,
                        fc.building as cabinBuilding,
                        fc.floor as cabinFloor,
                        fc.room_number as cabinRoom,
                        fc.description as cabinDescription,
                        cast(fp.is_active as unsigned) as active
                    from faculty_profiles fp
                    join users u on u.user_id = fp.user_id
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    join departments d on d.department_id = fp.department_id
                    left join faculty_cabins fc on fc.cabin_id = fp.cabin_id
                    where r.code = 'FACULTY'
                      and ast.code = 'ACTIVE'
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0
                           or locate(lower(:search), lower(fp.faculty_number)) > 0)
                    order by u.name, u.user_id
                    """,
            countQuery = """
                    select count(*)
                    from faculty_profiles fp
                    join users u on u.user_id = fp.user_id
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast
                      on ast.account_status_id = u.account_status_id
                    where r.code = 'FACULTY'
                      and ast.code = 'ACTIVE'
                      and (:search is null
                           or locate(lower(:search), lower(u.name)) > 0
                           or locate(lower(:search), lower(u.email)) > 0
                           or locate(lower(:search), lower(fp.faculty_number)) > 0)
                    """,
            nativeQuery = true)
    Page<FacultyProfileDetailsProjection> findApprovedProfiles(
            @Param("search") String search, Pageable pageable);

    @Query(value = """
            select
                fp.user_id as userId,
                u.name as name,
                u.email as email,
                u.phone as phone,
                fp.faculty_number as facultyNumber,
                fp.department_id as departmentId,
                d.code as departmentCode,
                d.name as departmentName,
                fp.designation as designation,
                fp.qualification as qualification,
                fp.research_interests as researchInterests,
                fp.bio as biography,
                fp.professional_experience as professionalExperience,
                case when exists (
                    select 1 from faculty_profile_pictures fpp
                    where fpp.user_id = fp.user_id
                ) then '/api/v1/faculty/profile/picture'
                else u.profile_picture end as profilePicture,
                fp.joined_on as joinedOn,
                cast(fp.is_listed_in_directory as unsigned) as listedInDirectory,
                fc.building as cabinBuilding,
                fc.floor as cabinFloor,
                fc.room_number as cabinRoom,
                fc.description as cabinDescription,
                cast(fp.is_active as unsigned) as active
            from faculty_profiles fp
            join users u on u.user_id = fp.user_id
            join departments d on d.department_id = fp.department_id
            left join faculty_cabins fc on fc.cabin_id = fp.cabin_id
            where fp.user_id = :userId
            """, nativeQuery = true)
    Optional<FacultyProfileDetailsProjection> findDetailsByUserId(
            @Param("userId") Long userId);

    @Query(value = """
            select
                cast(d.department_id as signed) as departmentId,
                d.code as code,
                d.name as name
            from departments d
            where d.is_active = 1
            order by d.name, d.department_id
            """, nativeQuery = true)
    List<DepartmentOptionProjection> findActiveDepartments();

    @Query(value = """
            select count(*)
            from departments d
            where d.department_id = :departmentId
              and d.is_active = 1
            """, nativeQuery = true)
    long countActiveDepartmentsById(@Param("departmentId") Integer departmentId);

    @Query(value = """
            select count(*)
            from departments d
            where d.department_id = :departmentId
            """, nativeQuery = true)
    long countDepartmentsById(@Param("departmentId") Integer departmentId);
}
