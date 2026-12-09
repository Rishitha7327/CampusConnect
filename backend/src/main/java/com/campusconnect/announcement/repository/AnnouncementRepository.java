package com.campusconnect.announcement.repository;

import com.campusconnect.announcement.entity.Announcement;
import com.campusconnect.reference.enums.AnnouncementStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("""
            select a from Announcement a
            where (:status is null or a.status = :status)
              and (:search is null
                   or locate(lower(:search), lower(a.title)) > 0
                   or locate(lower(:search), lower(a.body)) > 0)
            order by a.pinned desc, a.createdAt desc, a.announcementId desc
            """)
    Page<Announcement> searchForAdmin(
            @Param("status") AnnouncementStatus status,
            @Param("search") String search,
            Pageable pageable);

    @Query(
            value = """
                    select a.*
                    from announcements a
                    join announcement_statuses ast
                      on ast.announcement_status_id = a.announcement_status_id
                    where ast.code = 'PUBLISHED'
                      and (a.publish_at is null or a.publish_at <= :now)
                      and (a.expires_at is null or a.expires_at > :now)
                      and (
                          not exists (
                              select 1
                              from announcement_target_roles tr
                              where tr.announcement_id = a.announcement_id
                          )
                          or exists (
                              select 1
                              from announcement_target_roles tr
                              where tr.announcement_id = a.announcement_id
                                and tr.role_id = :roleId
                          )
                      )
                      and (
                          not exists (
                              select 1
                              from announcement_target_departments td
                              where td.announcement_id = a.announcement_id
                          )
                          or exists (
                              select 1
                              from announcement_target_departments td
                              where td.announcement_id = a.announcement_id
                                and td.department_id = :departmentId
                          )
                      )
                    order by a.is_pinned desc,
                             coalesce(a.published_at, a.publish_at, a.created_at) desc,
                             a.announcement_id desc
                    """,
            countQuery = """
                    select count(*)
                    from announcements a
                    join announcement_statuses ast
                      on ast.announcement_status_id = a.announcement_status_id
                    where ast.code = 'PUBLISHED'
                      and (a.publish_at is null or a.publish_at <= :now)
                      and (a.expires_at is null or a.expires_at > :now)
                      and (
                          not exists (
                              select 1
                              from announcement_target_roles tr
                              where tr.announcement_id = a.announcement_id
                          )
                          or exists (
                              select 1
                              from announcement_target_roles tr
                              where tr.announcement_id = a.announcement_id
                                and tr.role_id = :roleId
                          )
                      )
                      and (
                          not exists (
                              select 1
                              from announcement_target_departments td
                              where td.announcement_id = a.announcement_id
                          )
                          or exists (
                              select 1
                              from announcement_target_departments td
                              where td.announcement_id = a.announcement_id
                                and td.department_id = :departmentId
                          )
                      )
                    """,
            nativeQuery = true)
    Page<Announcement> findVisibleToRoleAndDepartment(
            @Param("now") LocalDateTime now,
            @Param("roleId") int roleId,
            @Param("departmentId") int departmentId,
            Pageable pageable);

    @Query(
            value = """
                    select u.user_id as userId, r.code as roleCode
                    from users u
                    join roles r on r.role_id = u.role_id
                    join account_statuses account_status
                      on account_status.account_status_id = u.account_status_id
                    left join student_profiles student_profile
                      on student_profile.user_id = u.user_id
                    left join faculty_profiles faculty_profile
                      on faculty_profile.user_id = u.user_id
                    where u.user_id > :afterUserId
                      and account_status.code = 'ACTIVE'
                      and r.code in ('STUDENT', 'FACULTY')
                      and exists (
                          select 1
                          from announcements a
                          join announcement_statuses announcement_status
                            on announcement_status.announcement_status_id = a.announcement_status_id
                          where a.announcement_id = :announcementId
                            and announcement_status.code = 'PUBLISHED'
                            and (a.publish_at is null or a.publish_at <= :now)
                            and (a.expires_at is null or a.expires_at > :now)
                      )
                      and (
                          not exists (
                              select 1 from announcement_target_roles target_role
                              where target_role.announcement_id = :announcementId
                          )
                          or exists (
                              select 1 from announcement_target_roles target_role
                              where target_role.announcement_id = :announcementId
                                and target_role.role_id = u.role_id
                          )
                      )
                      and (
                          not exists (
                              select 1 from announcement_target_departments target_department
                              where target_department.announcement_id = :announcementId
                          )
                          or exists (
                              select 1 from announcement_target_departments target_department
                              where target_department.announcement_id = :announcementId
                                and target_department.department_id =
                                    coalesce(student_profile.department_id, faculty_profile.department_id)
                          )
                      )
                    order by u.user_id
                    limit :batchSize
                    """,
            nativeQuery = true)
    List<AnnouncementNotificationRecipient> findNotificationRecipientIds(
            @Param("announcementId") long announcementId,
            @Param("now") LocalDateTime now,
            @Param("afterUserId") long afterUserId,
            @Param("batchSize") int batchSize);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Announcement a where a.announcementId = :announcementId")
    Optional<Announcement> findByIdForUpdate(
            @Param("announcementId") Long announcementId);
}
