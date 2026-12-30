package com.campusconnect.workspace.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.workspace.port.meeting.MeetingReminderSchedulingPort;
import com.campusconnect.workspace.dto.AdminDashboardResponse;
import com.campusconnect.workspace.dto.ApplicationResponse;
import com.campusconnect.workspace.dto.MeetingRequest;
import com.campusconnect.workspace.dto.MeetingRescheduleRequest;
import com.campusconnect.workspace.dto.MeetingResponse;
import com.campusconnect.workspace.dto.OpportunityPageResponse;
import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.dto.StudentDashboardResponse;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceService {

    private static final String MEETING_SELECT = """
            select mr.meeting_id, mr.slot_id, mr.faculty_id, fu.name as faculty_name,
                   mr.student_id, su.name as student_name, s.slot_date, s.start_time,
                   s.end_time, s.location_note, mr.purpose, mr.details, ms.code as status,
                   mr.requested_at, mr.responded_at, mr.response_note
            from meeting_requests mr
            join faculty_availability_slots s on s.slot_id = mr.slot_id
            join users fu on fu.user_id = mr.faculty_id
            join users su on su.user_id = mr.student_id
            join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
            """;

    private final JdbcTemplate jdbc;
    private final OpportunitySkillsRepository opportunitySkillsRepository;
    private final NotificationEventPort notificationEventPort;
    private final MeetingReminderSchedulingPort meetingReminderSchedulingPort;

    public WorkspaceService(
            JdbcTemplate jdbc,
            OpportunitySkillsRepository opportunitySkillsRepository,
            NotificationEventPort notificationEventPort,
            MeetingReminderSchedulingPort meetingReminderSchedulingPort) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.opportunitySkillsRepository = Objects.requireNonNull(
                opportunitySkillsRepository, "opportunitySkillsRepository must not be null");
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
        this.meetingReminderSchedulingPort = Objects.requireNonNull(
                meetingReminderSchedulingPort, "meetingReminderSchedulingPort must not be null");
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse studentDashboard(Long studentId) {
        int completion = jdbc.queryForObject("""
                select cast(round(
                    (case when nullif(trim(u.name), '') is not null then 1 else 0 end
                   + case when nullif(trim(u.email), '') is not null then 1 else 0 end
                   + case when nullif(trim(u.phone), '') is not null then 1 else 0 end
                   + case when u.date_of_birth is not null then 1 else 0 end
                   + case when nullif(trim(u.address), '') is not null then 1 else 0 end
                   + case when nullif(trim(u.profile_picture), '') is not null
                                or exists (select 1 from student_profile_pictures spp
                                           where spp.user_id = u.user_id)
                          then 1 else 0 end
                   + case when nullif(trim(st.student_number), '') is not null then 1 else 0 end
                   + case when d.department_id is not null then 1 else 0 end
                   + case when p.program_id is not null then 1 else 0 end
                   + case when st.current_semester_no is not null then 1 else 0 end
                   + case when st.admission_year is not null then 1 else 0 end) * 100 / 11
                ) as unsigned)
                from users u
                left join student_profiles st on st.user_id = u.user_id
                left join departments d on d.department_id = st.department_id
                left join programs p on p.program_id = st.program_id
                where u.user_id = ?
                """, Integer.class, studentId);
        long facultyCount = count("""
                select count(*) from faculty_profiles fp
                join users u on u.user_id = fp.user_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where fp.is_active = 1 and fp.is_listed_in_directory = 1 and ast.code = 'ACTIVE'
                """);
        long upcoming = count("""
                select count(*) from meeting_requests mr
                join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                join faculty_availability_slots s on s.slot_id = mr.slot_id
                where mr.student_id = ? and ms.code = 'APPROVED'
                  and (s.slot_date > current_date
                       or (s.slot_date = current_date and s.start_time > current_time))
                """, studentId);
        long pending = count("""
                select count(*) from meeting_requests mr
                join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                where mr.student_id = ? and ms.code = 'PENDING'
                """, studentId);
        long opportunities = count("""
                select count(*) from opportunities o
                where o.is_active = 1
                  and (o.application_deadline is null or o.application_deadline >= current_timestamp)
                  and (o.department_id is null or o.department_id = (
                      select department_id from student_profiles where user_id = ?))
                """, studentId);
        List<Map<String, Object>> applicationRows = jdbc.query("""
                select ias.code as status, count(*) as total
                from internship_applications ia
                join internship_application_statuses ias
                  on ias.internship_application_status_id = ia.internship_application_status_id
                where ia.student_id = ?
                group by ias.code
                order by ias.code
                """, (rs, row) -> Map.of("status", rs.getString("status"), "total", rs.getLong("total")),
                studentId);
        Map<String, Long> applicationsByStatus = new LinkedHashMap<>();
        long applicationCount = 0;
        for (Map<String, Object> row : applicationRows) {
            long total = (Long) row.get("total");
            applicationsByStatus.put((String) row.get("status"), total);
            applicationCount += total;
        }
        return new StudentDashboardResponse(
                completion, facultyCount, upcoming, pending, opportunities,
                applicationCount, Map.copyOf(applicationsByStatus));
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse adminDashboard() {
        long totalUsers = count("select count(*) from users");
        long pendingApprovals = count("""
                select count(*) from users u
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where ast.code = 'PENDING'
                """);
        long activeStudents = count("""
                select count(*) from users u
                join roles r on r.role_id = u.role_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where r.code = 'STUDENT' and ast.code = 'ACTIVE'
                """);
        long activeFaculty = count("""
                select count(*) from users u
                join roles r on r.role_id = u.role_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where r.code = 'FACULTY' and ast.code = 'ACTIVE'
                """);
        long activeDepartments = count("select count(*) from departments where is_active = 1");
        long activeOpportunities = count("""
                select count(*) from opportunities
                where is_active = 1
                  and (application_deadline is null or application_deadline >= current_timestamp)
                """);
        long publishedAnnouncements = count("""
                select count(*) from announcements a
                join announcement_statuses ans on ans.announcement_status_id = a.announcement_status_id
                where ans.code = 'PUBLISHED'
                """);
        return new AdminDashboardResponse(
                totalUsers,
                pendingApprovals,
                activeStudents,
                activeFaculty,
                activeDepartments,
                activeOpportunities,
                publishedAnnouncements);
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> listOpportunities(Long studentId) {
        List<OpportunityResponse> opportunities = jdbc.query(OpportunityRowSupport.SELECT_COLUMNS + """
                where o.is_active = 1
                  and (o.application_deadline is null or o.application_deadline >= current_timestamp)
                  and (o.department_id is null or o.department_id = (
                      select department_id from student_profiles where user_id = ?))
                order by o.last_verified_at is null, o.last_verified_at desc,
                         o.application_deadline is null, o.application_deadline, o.created_at desc
                """, OpportunityRowSupport::mapRow, studentId);
        return OpportunityRowSupport.withSkills(opportunities, opportunitySkillsRepository);
    }

    @Transactional(readOnly = true)
    public OpportunityPageResponse searchOpportunities(
            Long studentId,
            String search,
            String category,
            Integer departmentId,
            String location,
            String workMode,
            String skill,
            String paid,
            String deadlineStatus,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);

        StringBuilder where = new StringBuilder("""
                where (o.department_id is null or o.department_id = (
                    select department_id from student_profiles where user_id = ?))
                """);
        java.util.List<Object> params = new java.util.ArrayList<>();
        params.add(studentId);

        String statusFilter = deadlineStatus == null ? "OPEN" : deadlineStatus.trim().toUpperCase(java.util.Locale.ROOT);
        if ("EXPIRED".equals(statusFilter)) {
            where.append(" and (o.is_active = 0 or (o.application_deadline is not null and o.application_deadline < current_timestamp))");
        } else if ("EXPIRING_SOON".equals(statusFilter)) {
            where.append(" and o.is_active = 1 and o.application_deadline is not null and o.application_deadline >= current_timestamp and o.application_deadline <= date_add(current_timestamp, interval 7 day)");
        } else if (!"ALL".equals(statusFilter)) {
            where.append(" and o.is_active = 1 and (o.application_deadline is null or o.application_deadline >= current_timestamp)");
        }

        String normalizedSearch = normalize(search);
        if (normalizedSearch != null) {
            String like = "%" + normalizedSearch.toLowerCase(java.util.Locale.ROOT) + "%";
            where.append("""
                     and (lower(o.title) like ? or lower(o.company_name) like ?
                          or lower(coalesce(o.description, '')) like ?
                          or exists (select 1 from opportunity_skills os
                                     where os.opportunity_id = o.opportunity_id and lower(os.skill_name) like ?))
                    """);
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        String normalizedCategory = normalize(category);
        if (normalizedCategory != null) {
            where.append(" and upper(o.category) = ?");
            params.add(normalizedCategory.toUpperCase(java.util.Locale.ROOT));
        }
        if (departmentId != null) {
            where.append(" and o.department_id = ?");
            params.add(departmentId);
        }
        String normalizedLocation = normalize(location);
        if (normalizedLocation != null) {
            where.append(" and lower(coalesce(o.location, '')) like ?");
            params.add("%" + normalizedLocation.toLowerCase(java.util.Locale.ROOT) + "%");
        }
        String normalizedWorkMode = normalize(workMode);
        if (normalizedWorkMode != null) {
            where.append(" and upper(coalesce(o.work_mode, case when o.is_remote = 1 then 'REMOTE' else 'ONSITE' end)) = ?");
            params.add(normalizedWorkMode.toUpperCase(java.util.Locale.ROOT));
        }
        String normalizedSkill = normalize(skill);
        if (normalizedSkill != null) {
            where.append("""
                     and exists (select 1 from opportunity_skills os
                                 where os.opportunity_id = o.opportunity_id and lower(os.skill_name) like ?)
                    """);
            params.add("%" + normalizedSkill.toLowerCase(java.util.Locale.ROOT) + "%");
        }
        String normalizedPaid = normalize(paid);
        if ("PAID".equalsIgnoreCase(normalizedPaid)) {
            where.append(" and o.is_paid = 1");
        } else if ("UNPAID".equalsIgnoreCase(normalizedPaid)) {
            where.append(" and o.is_paid = 0");
        }

        String countSql = "select count(*) from opportunities o " + where;
        long totalElements = count(countSql, params.toArray());
        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);

        java.util.List<Object> pageParams = new java.util.ArrayList<>(params);
        pageParams.add(safeSize);
        pageParams.add(safePage * safeSize);

        List<OpportunityResponse> opportunities = jdbc.query(
                OpportunityRowSupport.SELECT_COLUMNS + where + """
                         order by o.last_verified_at is null, o.last_verified_at desc,
                                  o.application_deadline is null, o.application_deadline, o.created_at desc
                         limit ? offset ?
                        """,
                OpportunityRowSupport::mapRow,
                pageParams.toArray());

        return new OpportunityPageResponse(
                OpportunityRowSupport.withSkills(opportunities, opportunitySkillsRepository),
                safePage,
                safeSize,
                totalElements,
                totalPages);
    }

    @Transactional
    public void apply(Long studentId, Long opportunityId, String coverLetter) {
        apply(studentId, opportunityId, coverLetter, false);
    }

    @Transactional
    public void apply(Long studentId, Long opportunityId, String coverLetter, boolean externalConfirmed) {
        requireStudentProfile(studentId);
        List<ApplicationTarget> opportunities = jdbc.query("""
                select o.title, o.apply_url from opportunities o
                where o.opportunity_id = ? and o.is_active = 1
                  and (o.application_deadline is null or o.application_deadline >= current_timestamp)
                  and (o.department_id is null or o.department_id = (
                      select department_id from student_profiles where user_id = ?))
                for update
                """, (rs, row) -> new ApplicationTarget(
                        rs.getString("title"), rs.getString("apply_url")),
                opportunityId, studentId);
        if (opportunities.isEmpty()) {
            throw new ResourceNotFoundException(
                    "OPPORTUNITY_NOT_FOUND", "This opportunity is not open to your account.");
        }
        ApplicationTarget applicationTarget = opportunities.getFirst();
        String applyUrl = applicationTarget.applyUrl();
        boolean isExternal = applyUrl != null && !applyUrl.isBlank();
        if (isExternal && !externalConfirmed) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "EXTERNAL_CONFIRMATION_REQUIRED",
                    "Please apply on the company website first and confirm submission before recording.");
        }
        if (count("""
                select count(*) from internship_applications
                where opportunity_id = ? and student_id = ?
                """, opportunityId, studentId) > 0) {
            throw conflict("DUPLICATE_APPLICATION", "You have already applied to this opportunity.");
        }
        String mode = isExternal ? "EXTERNAL_CONFIRMED" : "INTERNAL";
        try {
            jdbc.update("""
                    insert into internship_applications
                        (opportunity_id, student_id, internship_application_status_id,
                         cover_letter, application_mode, external_confirmed_at)
                    values (?, ?, (select internship_application_status_id
                                   from internship_application_statuses where code = 'APPLIED'),
                            ?, ?, ?)
                    """,
                    opportunityId,
                    studentId,
                    normalize(coverLetter),
                    mode,
                    isExternal ? LocalDateTime.now() : null);
            notificationEventPort.create(new NotificationEvent(
                    "application:" + opportunityId + ":student:" + studentId + ":APPLIED",
                    studentId,
                    NotificationKind.INTERNSHIP,
                    "Application submitted",
                    "Your application for " + applicationTarget.title() + " has been recorded.",
                    "OPPORTUNITY",
                    opportunityId,
                    "/student/applications",
                    NotificationEmailTemplate.INTERNSHIP_APPLICATION,
                    "View application",
                    Map.of("Opportunity", applicationTarget.title())));
        } catch (DuplicateKeyException exception) {
            throw conflict("DUPLICATE_APPLICATION", "You have already applied to this opportunity.");
        }
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplications(Long studentId) {
        return jdbc.query("""
                select ia.application_id, ia.opportunity_id, o.title, o.company_name,
                       ia.applied_at,
                       case when ias.code = 'APPLIED' then 'SUBMITTED' else ias.code end as status,
                       ia.application_mode, o.source_name, o.apply_url, ia.remarks
                from internship_applications ia
                join opportunities o on o.opportunity_id = ia.opportunity_id
                join internship_application_statuses ias
                  on ias.internship_application_status_id = ia.internship_application_status_id
                where ia.student_id = ?
                order by ia.applied_at desc, ia.application_id desc
                """, (rs, row) -> new ApplicationResponse(
                rs.getLong("application_id"),
                rs.getLong("opportunity_id"),
                rs.getString("title"),
                rs.getString("company_name"),
                localDateTime(rs, "applied_at"),
                rs.getString("status"),
                rs.getString("application_mode"),
                rs.getString("source_name"),
                rs.getString("apply_url"),
                rs.getString("remarks")), studentId);
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> listStudentMeetings(Long studentId) {
        return jdbc.query(MEETING_SELECT + """
                where mr.student_id = ?
                order by s.slot_date desc, s.start_time desc, mr.meeting_id desc
                """, this::meetingResponse, studentId);
    }

    @Transactional(readOnly = true)
    public List<MeetingResponse> listFacultyMeetings(Long facultyId) {
        return jdbc.query(MEETING_SELECT + """
                where mr.faculty_id = ?
                order by case when ms.code = 'PENDING' then 0 else 1 end,
                         s.slot_date, s.start_time, mr.meeting_id
                """, this::meetingResponse, facultyId);
    }

    @Transactional
    public MeetingResponse requestMeeting(Long studentId, MeetingRequest request) {
        requireStudentProfile(studentId);
        List<Long> slots = jdbc.query("""
                select s.slot_id
                from faculty_availability_slots s
                join faculty_profiles fp on fp.user_id = s.faculty_id
                join users u on u.user_id = fp.user_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where s.slot_id = ? and s.is_active = 1
                  and (s.slot_date > current_date
                       or (s.slot_date = current_date and s.start_time > current_time))
                  and fp.is_active = 1 and fp.is_listed_in_directory = 1 and ast.code = 'ACTIVE'
                for update
                """, (rs, row) -> rs.getLong(1), request.slotId());
        if (slots.isEmpty()) {
            throw new ResourceNotFoundException(
                    "AVAILABILITY_SLOT_NOT_FOUND", "This availability slot is no longer available.");
        }
        if (count("select count(*) from meeting_bookings where slot_id = ?", request.slotId()) > 0
                || count("""
                        select count(*) from meeting_requests mr
                        join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                        where mr.slot_id = ? and ms.code = 'PENDING'
                        """, request.slotId()) > 0) {
            throw conflict("MEETING_SLOT_UNAVAILABLE", "This availability slot has already been requested or booked.");
        }
        Long facultyId = jdbc.queryForObject(
                "select faculty_id from faculty_availability_slots where slot_id = ?",
                Long.class, request.slotId());
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbc.update(connection -> {
                var statement = connection.prepareStatement("""
                        insert into meeting_requests
                            (slot_id, faculty_id, student_id, meeting_status_id, purpose, details)
                        values (?, ?, ?, (select meeting_status_id from meeting_statuses where code = 'PENDING'),
                                ?, ?)
                        """, java.sql.Statement.RETURN_GENERATED_KEYS);
                statement.setLong(1, request.slotId());
                statement.setLong(2, facultyId);
                statement.setLong(3, studentId);
                statement.setString(4, request.purpose().trim());
                statement.setString(5, normalize(request.details()));
                return statement;
            }, keyHolder);
            Number generatedId = keyHolder.getKey();
            if (generatedId == null) {
                throw new IllegalStateException("The database did not return the new meeting request ID.");
            }
            Long meetingId = generatedId.longValue();
            MeetingResponse meeting = jdbc.queryForObject(
                    MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
            notificationEventPort.create(new NotificationEvent(
                    "meeting:" + meetingId + ":REQUESTED:faculty:" + facultyId,
                    facultyId,
                    NotificationKind.MEETING,
                    "New meeting request",
                    meeting.studentName() + " has requested a meeting.",
                    "MEETING",
                    meetingId,
                    "/faculty/meetings",
                    NotificationEmailTemplate.MEETING_REQUEST,
                    "Review request",
                    Map.of(
                            "Student", meeting.studentName(),
                            "Date", meeting.slotDate().toString(),
                            "Time", meeting.startTime() + " - " + meeting.endTime())));
            return meeting;
        } catch (DuplicateKeyException exception) {
            throw conflict("DUPLICATE_MEETING_REQUEST", "You already requested this availability slot.");
        }
    }

    @Transactional
    public MeetingResponse acceptMeeting(Long facultyId, Long meetingId) {
        MeetingResponse meeting = requireOwnedPendingMeeting(facultyId, meetingId);
        List<Long> bookings = jdbc.query(
                "select slot_id from meeting_bookings where slot_id = ? for update",
                (rs, row) -> rs.getLong(1), meeting.slotId());
        if (!bookings.isEmpty()) {
            throw conflict("MEETING_SLOT_UNAVAILABLE", "This availability slot has already been booked.");
        }
        jdbc.update("""
                update meeting_requests
                set meeting_status_id = (select meeting_status_id from meeting_statuses where code = 'APPROVED'),
                    responded_at = current_timestamp, response_note = null
                where meeting_id = ? and faculty_id = ?
                """, meetingId, facultyId);
        jdbc.update("insert into meeting_bookings (slot_id, meeting_id) values (?, ?)",
                meeting.slotId(), meetingId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        notifyMeetingStudent(updated, "ACCEPTED", "Meeting accepted",
                "Your meeting request has been accepted.");
        meetingReminderSchedulingPort.schedule(meetingId);
        return updated;
    }

    @Transactional
    public MeetingResponse rejectMeeting(Long facultyId, Long meetingId, String responseNote) {
        requireOwnedPendingMeeting(facultyId, meetingId);
        jdbc.update("""
                update meeting_requests
                set meeting_status_id = (select meeting_status_id from meeting_statuses where code = 'REJECTED'),
                    responded_at = current_timestamp, response_note = ?
                where meeting_id = ? and faculty_id = ?
                """, normalize(responseNote), meetingId, facultyId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        notifyMeetingStudent(updated, "REJECTED", "Meeting request update",
                "Your meeting request was not accepted.");
        return updated;
    }

    @Transactional
    public MeetingResponse cancelStudentMeeting(Long studentId, Long meetingId) {
        return cancelStudentMeeting(studentId, meetingId, null);
    }

    @Transactional
    public MeetingResponse cancelStudentMeeting(Long studentId, Long meetingId, String reason) {
        requireStudentProfile(studentId);
        List<MeetingResponse> meetings = jdbc.query(MEETING_SELECT + """
                where mr.meeting_id = ? and mr.student_id = ?
                for update
                """, this::meetingResponse, meetingId, studentId);
        if (meetings.isEmpty()) {
            throw new ResourceNotFoundException("MEETING_NOT_FOUND", "The meeting request was not found.");
        }
        MeetingResponse meeting = meetings.getFirst();
        boolean wasApproved = "APPROVED".equals(meeting.status());
        if (!"PENDING".equals(meeting.status()) && !wasApproved) {
            throw conflict(
                    "MEETING_NOT_CANCELLABLE",
                    "Only pending or accepted meetings can be cancelled.");
        }
        if (wasApproved) {
            jdbc.update("delete from meeting_bookings where meeting_id = ?", meetingId);
        }
        jdbc.update("""
                update meeting_requests
                set meeting_status_id = (select meeting_status_id
                                         from meeting_statuses where code = 'CANCELLED'),
                    cancelled_by_user_id = ?, responded_at = current_timestamp,
                    response_note = ?
                where meeting_id = ? and student_id = ?
                """, studentId, normalize(reason), meetingId, studentId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        if (wasApproved) {
            meetingReminderSchedulingPort.schedule(meetingId);
        }
        notificationEventPort.create(new NotificationEvent(
                "meeting:" + meetingId + ":CANCELLED:faculty:" + updated.facultyId(),
                updated.facultyId(),
                NotificationKind.MEETING,
                wasApproved ? "Meeting cancelled" : "Meeting request cancelled",
                updated.studentName() + (wasApproved
                        ? " cancelled an accepted meeting."
                        : " cancelled a meeting request."),
                "MEETING",
                meetingId,
                "/faculty/meetings",
                NotificationEmailTemplate.MEETING_STATUS_UPDATE,
                "View meeting requests",
                Map.of(
                        "Date", updated.slotDate().toString(),
                        "Time", updated.startTime() + " - " + updated.endTime())));
        return updated;
    }

    @Transactional
    public MeetingResponse cancelFacultyMeeting(Long facultyId, Long meetingId, String reason) {
        List<MeetingResponse> meetings = jdbc.query(MEETING_SELECT + """
                where mr.meeting_id = ? and mr.faculty_id = ?
                for update
                """, this::meetingResponse, meetingId, facultyId);
        if (meetings.isEmpty()) {
            throw new ResourceNotFoundException("MEETING_NOT_FOUND", "The meeting request was not found.");
        }
        MeetingResponse meeting = meetings.getFirst();
        if (!"APPROVED".equals(meeting.status())) {
            throw conflict(
                    "MEETING_NOT_CANCELLABLE",
                    "Only accepted meetings can be cancelled. Use reject for pending requests.");
        }
        jdbc.update("delete from meeting_bookings where meeting_id = ?", meetingId);
        jdbc.update("""
                update meeting_requests
                set meeting_status_id = (select meeting_status_id
                                         from meeting_statuses where code = 'CANCELLED'),
                    cancelled_by_user_id = ?, responded_at = current_timestamp,
                    response_note = ?
                where meeting_id = ? and faculty_id = ?
                """, facultyId, normalize(reason), meetingId, facultyId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        meetingReminderSchedulingPort.schedule(meetingId);
        notifyMeetingStudent(updated, "CANCELLED", "Meeting cancelled",
                "Your accepted meeting has been cancelled by faculty.");
        return updated;
    }

    @Transactional
    public MeetingResponse rescheduleStudentMeeting(
            Long studentId, Long meetingId, MeetingRescheduleRequest request) {
        requireStudentProfile(studentId);
        List<MeetingResponse> meetings = jdbc.query(MEETING_SELECT + """
                where mr.meeting_id = ? and mr.student_id = ?
                for update
                """, this::meetingResponse, meetingId, studentId);
        if (meetings.isEmpty()) {
            throw new ResourceNotFoundException("MEETING_NOT_FOUND", "The meeting request was not found.");
        }
        MeetingResponse meeting = meetings.getFirst();
        boolean wasApproved = "APPROVED".equals(meeting.status());
        if (!"PENDING".equals(meeting.status()) && !wasApproved) {
            throw conflict(
                    "MEETING_NOT_RESCHEDULABLE",
                    "Only pending or accepted meetings can be rescheduled.");
        }
        if (meeting.slotId().equals(request.newSlotId())) {
            throw conflict("MEETING_SLOT_UNCHANGED", "Please choose a different availability slot.");
        }
        lockAndValidateTargetSlotForFaculty(request.newSlotId(), meeting.facultyId());
        if (wasApproved) {
            jdbc.update("delete from meeting_bookings where meeting_id = ?", meetingId);
        }
        jdbc.update("""
                update meeting_requests
                set slot_id = ?,
                    meeting_status_id = (select meeting_status_id
                                         from meeting_statuses where code = 'PENDING'),
                    responded_at = null,
                    response_note = ?
                where meeting_id = ? and student_id = ?
                """, request.newSlotId(), normalize(request.reason()), meetingId, studentId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        if (wasApproved) {
            meetingReminderSchedulingPort.schedule(meetingId);
        }
        notificationEventPort.create(new NotificationEvent(
                "meeting:" + meetingId + ":RESCHEDULED:" + request.newSlotId() + ":faculty:" + updated.facultyId(),
                updated.facultyId(),
                NotificationKind.MEETING,
                "Meeting reschedule requested",
                updated.studentName() + " requested to reschedule a meeting.",
                "MEETING",
                meetingId,
                "/faculty/meetings",
                NotificationEmailTemplate.MEETING_REQUEST,
                "Review request",
                Map.of(
                        "Student", updated.studentName(),
                        "Date", updated.slotDate().toString(),
                        "Time", updated.startTime() + " - " + updated.endTime())));
        return updated;
    }

    @Transactional
    public MeetingResponse rescheduleFacultyMeeting(
            Long facultyId, Long meetingId, MeetingRescheduleRequest request) {
        List<MeetingResponse> meetings = jdbc.query(MEETING_SELECT + """
                where mr.meeting_id = ? and mr.faculty_id = ?
                for update
                """, this::meetingResponse, meetingId, facultyId);
        if (meetings.isEmpty()) {
            throw new ResourceNotFoundException("MEETING_NOT_FOUND", "The meeting request was not found.");
        }
        MeetingResponse meeting = meetings.getFirst();
        if (!"APPROVED".equals(meeting.status())) {
            throw conflict(
                    "MEETING_NOT_RESCHEDULABLE",
                    "Only accepted meetings can be rescheduled by faculty.");
        }
        if (meeting.slotId().equals(request.newSlotId())) {
            throw conflict("MEETING_SLOT_UNCHANGED", "Please choose a different availability slot.");
        }
        lockAndValidateTargetSlotForFaculty(request.newSlotId(), facultyId);
        jdbc.update("delete from meeting_bookings where meeting_id = ?", meetingId);
        jdbc.update("""
                update meeting_requests
                set slot_id = ?, responded_at = current_timestamp, response_note = ?
                where meeting_id = ? and faculty_id = ?
                """, request.newSlotId(), normalize(request.reason()), meetingId, facultyId);
        jdbc.update("insert into meeting_bookings (slot_id, meeting_id) values (?, ?)",
                request.newSlotId(), meetingId);
        MeetingResponse updated = jdbc.queryForObject(
                MEETING_SELECT + " where mr.meeting_id = ?", this::meetingResponse, meetingId);
        meetingReminderSchedulingPort.schedule(meetingId);
        notifyMeetingStudent(updated, "RESCHEDULED:" + request.newSlotId(), "Meeting rescheduled",
                "Your meeting has been rescheduled to a new time slot.");
        return updated;
    }

    private void lockAndValidateTargetSlotForFaculty(Long slotId, Long expectedFacultyId) {
        List<Long> slots = jdbc.query("""
                select s.slot_id
                from faculty_availability_slots s
                join faculty_profiles fp on fp.user_id = s.faculty_id
                join users u on u.user_id = fp.user_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where s.slot_id = ? and s.faculty_id = ? and s.is_active = 1
                  and (s.slot_date > current_date
                       or (s.slot_date = current_date and s.start_time > current_time))
                  and fp.is_active = 1 and fp.is_listed_in_directory = 1 and ast.code = 'ACTIVE'
                for update
                """, (rs, row) -> rs.getLong(1), slotId, expectedFacultyId);
        if (slots.isEmpty()) {
            throw new ResourceNotFoundException(
                    "AVAILABILITY_SLOT_NOT_FOUND",
                    "The selected availability slot is no longer available for this faculty member.");
        }
        if (count("select count(*) from meeting_bookings where slot_id = ?", slotId) > 0
                || count("""
                        select count(*) from meeting_requests mr
                        join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                        where mr.slot_id = ? and ms.code = 'PENDING'
                        """, slotId) > 0) {
            throw conflict("MEETING_SLOT_UNAVAILABLE", "The selected availability slot has already been requested or booked.");
        }
    }

    private MeetingResponse requireOwnedPendingMeeting(Long facultyId, Long meetingId) {
        List<MeetingResponse> meetings = jdbc.query(MEETING_SELECT + """
                where mr.meeting_id = ? and mr.faculty_id = ?
                for update
                """, this::meetingResponse, meetingId, facultyId);
        if (meetings.isEmpty()) {
            throw new ResourceNotFoundException("MEETING_NOT_FOUND", "The meeting request was not found.");
        }
        MeetingResponse meeting = meetings.get(0);
        if (!"PENDING".equals(meeting.status())) {
            throw conflict("MEETING_ALREADY_RESPONDED", "This meeting request has already been decided.");
        }
        return meeting;
    }

    private void requireStudentProfile(Long studentId) {
        if (count("select count(*) from student_profiles where user_id = ?", studentId) == 0) {
            throw new ResourceNotFoundException(
                    "STUDENT_PROFILE_NOT_FOUND",
                    "Your academic student profile is not provisioned. Ask an administrator to enter "
                            + "your official student number, department, program, semester, and admission year.");
        }
    }

    private void notifyMeetingStudent(
            MeetingResponse meeting, String status, String title, String message) {
        notificationEventPort.create(new NotificationEvent(
                "meeting:" + meeting.meetingId() + ":" + status + ":student:" + meeting.studentId(),
                meeting.studentId(),
                NotificationKind.MEETING,
                title,
                message,
                "MEETING",
                meeting.meetingId(),
                "/student/communication",
                NotificationEmailTemplate.MEETING_STATUS_UPDATE,
                "View meeting",
                Map.of(
                        "Faculty", meeting.facultyName(),
                        "Date", meeting.slotDate().toString(),
                        "Time", meeting.startTime() + " - " + meeting.endTime())));
    }

    private record ApplicationTarget(String title, String applyUrl) {
    }

    private long count(String sql, Object... args) {
        Long result = jdbc.queryForObject(sql, Long.class, args);
        return result == null ? 0 : result;
    }

    private MeetingResponse meetingResponse(ResultSet rs, int row) throws SQLException {
        return new MeetingResponse(
                rs.getLong("meeting_id"),
                rs.getLong("slot_id"),
                rs.getLong("faculty_id"),
                rs.getString("faculty_name"),
                rs.getLong("student_id"),
                rs.getString("student_name"),
                rs.getDate("slot_date").toLocalDate(),
                rs.getTime("start_time").toLocalTime(),
                rs.getTime("end_time").toLocalTime(),
                rs.getString("location_note"),
                rs.getString("purpose"),
                rs.getString("details"),
                rs.getString("status"),
                localDateTime(rs, "requested_at"),
                localDateTime(rs, "responded_at"),
                rs.getString("response_note"));
    }

    private LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        java.sql.Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private Integer durationMonths(ResultSet rs) throws SQLException {
        int value = rs.getInt("duration_months");
        return rs.wasNull() ? null : value;
    }

    private Integer nullableInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    private List<OpportunityResponse> withSkills(List<OpportunityResponse> opportunities) {
        Map<Long, List<String>> skills = opportunitySkillsRepository.findByOpportunityIds(
                opportunities.stream().map(OpportunityResponse::opportunityId).toList());
        return opportunities.stream()
                .map(opportunity -> new OpportunityResponse(
                        opportunity.opportunityId(),
                        opportunity.type(),
                        opportunity.title(),
                        opportunity.companyName(),
                        opportunity.departmentId(),
                        opportunity.departmentName(),
                        opportunity.description(),
                        opportunity.eligibilityCriteria(),
                        opportunity.location(),
                        opportunity.remote(),
                        opportunity.stipendAmount(),
                        opportunity.currency(),
                        opportunity.durationMonths(),
                        opportunity.applyUrl(),
                        opportunity.applicationDeadline(),
                        skills.getOrDefault(opportunity.opportunityId(), List.of())))
                .toList();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
