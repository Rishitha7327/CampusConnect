package com.campusconnect.academic.repository;

import java.util.List;
import java.util.Optional;

import com.campusconnect.academic.entity.FacultyDirectoryEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FacultyDirectoryRepository extends JpaRepository<FacultyDirectoryEntry, Long> {

    @Query(
            value = """
                    select
                        v.faculty_user_id as facultyId,
                        v.faculty_name as name,
                        v.email as email,
                        v.faculty_number as facultyNumber,
                        case when exists (
                            select 1 from faculty_profile_pictures fpp
                            where fpp.user_id = v.faculty_user_id
                        ) then concat('/api/v1/student/faculty/', v.faculty_user_id, '/picture')
                        else v.profile_picture end as profilePicture,
                        v.designation as designation,
                        v.department_id as departmentId,
                        v.department_name as departmentName,
                        v.qualification as qualification,
                        v.research_interests as researchInterests,
                        fp.bio as biography,
                        fp.professional_experience as professionalExperience,
                        cast(case when fp.cabin_id is null then 0 else 1 end as signed) as cabinAssigned,
                        v.cabin_building as cabinBuilding,
                        v.cabin_floor as cabinFloor,
                        v.cabin_room as cabinRoom,
                        fc.description as cabinDescription
                    from v_faculty_directory v
                    join faculty_profiles fp on fp.user_id = v.faculty_user_id
                    left join faculty_cabins fc on fc.cabin_id = fp.cabin_id
                    where fp.is_active = 1
                      and (:search is null
                           or locate(lower(:search), lower(v.faculty_name)) > 0)
                      and (:departmentId is null or v.department_id = :departmentId)
                      and (:designation is null or v.designation = :designation)
                      and (:hasCabin is null
                           or (:hasCabin = true and v.cabin_room is not null)
                           or (:hasCabin = false and v.cabin_room is null))
                    order by v.faculty_name, v.faculty_user_id
                    """,
            countQuery = """
                    select count(*)
                    from v_faculty_directory v
                    where exists (
                            select 1 from faculty_profiles active_fp
                            where active_fp.user_id = v.faculty_user_id
                              and active_fp.is_active = 1
                        )
                      and (:search is null
                           or locate(lower(:search), lower(v.faculty_name)) > 0)
                      and (:departmentId is null or v.department_id = :departmentId)
                      and (:designation is null or v.designation = :designation)
                      and (:hasCabin is null
                           or (:hasCabin = true and v.cabin_room is not null)
                           or (:hasCabin = false and v.cabin_room is null))
                    """,
            nativeQuery = true)
    Page<FacultyDirectoryProjection> searchDirectory(
            @Param("search") String search,
            @Param("departmentId") Integer departmentId,
            @Param("designation") String designation,
            @Param("hasCabin") Boolean hasCabin,
            Pageable pageable);

    @Query(value = """
            select
                v.faculty_user_id as facultyId,
                v.faculty_name as name,
                v.email as email,
                v.faculty_number as facultyNumber,
                case when exists (
                    select 1 from faculty_profile_pictures fpp
                    where fpp.user_id = v.faculty_user_id
                ) then concat('/api/v1/student/faculty/', v.faculty_user_id, '/picture')
                else v.profile_picture end as profilePicture,
                v.designation as designation,
                v.department_id as departmentId,
                v.department_name as departmentName,
                v.qualification as qualification,
                v.research_interests as researchInterests,
                fp.bio as biography,
                fp.professional_experience as professionalExperience,
                cast(case when fp.cabin_id is null then 0 else 1 end as signed) as cabinAssigned,
                v.cabin_building as cabinBuilding,
                v.cabin_floor as cabinFloor,
                v.cabin_room as cabinRoom,
                fc.description as cabinDescription
            from v_faculty_directory v
            join faculty_profiles fp on fp.user_id = v.faculty_user_id
            left join faculty_cabins fc on fc.cabin_id = fp.cabin_id
            where v.faculty_user_id = :facultyId
              and fp.is_active = 1
            """, nativeQuery = true)
    Optional<FacultyDirectoryProjection> findListedFacultyById(
            @Param("facultyId") Long facultyId);

    @Query(value = """
            select distinct
                v.department_id as departmentId,
                v.department_name as departmentName
            from v_faculty_directory v
            join faculty_profiles fp
              on fp.user_id = v.faculty_user_id and fp.is_active = 1
            order by v.department_name
            """, nativeQuery = true)
    List<FacultyDepartmentProjection> findDirectoryDepartments();

    @Query(value = """
            select distinct v.designation as designation
            from v_faculty_directory v
            join faculty_profiles fp
              on fp.user_id = v.faculty_user_id and fp.is_active = 1
            order by v.designation
            """, nativeQuery = true)
    List<FacultyDesignationProjection> findDirectoryDesignations();
}
