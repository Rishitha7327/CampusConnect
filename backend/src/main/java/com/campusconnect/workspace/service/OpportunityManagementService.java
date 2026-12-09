package com.campusconnect.workspace.service;

import java.net.URI;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import com.campusconnect.common.audit.AuditEvent;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.exception.ResourceNotFoundException;
import com.campusconnect.common.port.AuditPort;
import com.campusconnect.notification.port.events.NotificationEvent;
import com.campusconnect.notification.port.events.NotificationEventPort;
import com.campusconnect.notification.port.events.NotificationEmailTemplate;
import com.campusconnect.notification.port.events.NotificationKind;
import com.campusconnect.workspace.dto.ApplicationStatusUpdateRequest;
import com.campusconnect.workspace.dto.ManagedApplicationResponse;
import com.campusconnect.workspace.dto.OpportunityCreateRequest;
import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.dto.OpportunityTypeOptionResponse;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OpportunityManagementService {

    private static final String OPPORTUNITY_SELECT = """
            select o.opportunity_id, ot.code as type, o.title, o.company_name,
                   o.department_id, d.name as department_name, o.description,
                   o.eligibility_criteria, o.location, o.is_remote, o.stipend_amount,
                   o.currency, o.duration_months, o.apply_url, o.application_deadline
            from opportunities o
            join opportunity_types ot on ot.opportunity_type_id = o.opportunity_type_id
            left join departments d on d.department_id = o.department_id
            """;

    private final JdbcTemplate jdbc;
    private final OpportunitySkillsRepository skillsRepository;
    private final AuditPort auditPort;
    private final NotificationEventPort notificationEventPort;

    public OpportunityManagementService(
            JdbcTemplate jdbc,
            OpportunitySkillsRepository skillsRepository,
            AuditPort auditPort,
            NotificationEventPort notificationEventPort) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.skillsRepository = Objects.requireNonNull(
                skillsRepository, "skillsRepository must not be null");
        this.auditPort = Objects.requireNonNull(auditPort, "auditPort must not be null");
        this.notificationEventPort = Objects.requireNonNull(
                notificationEventPort, "notificationEventPort must not be null");
    }

    @Transactional(readOnly = true)
    public List<OpportunityTypeOptionResponse> listActiveTypes() {
        return jdbc.query("""
                select code, name
                from opportunity_types
                where is_active = 1
                order by sort_order, name
                """, (rs, row) -> new OpportunityTypeOptionResponse(
                rs.getString("code"), rs.getString("name")));
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> listManagedOpportunities(Long actorId, String actorRole) {
        List<OpportunityResponse> opportunities = jdbc.query(OpportunityRowSupport.SELECT_COLUMNS + """
                where (? = 'ADMIN' or o.posted_by_user_id = ?)
                order by o.is_active desc, o.created_at desc, o.opportunity_id desc
                """, OpportunityRowSupport::mapRow, actorRole, actorId);
        return OpportunityRowSupport.withSkills(opportunities, skillsRepository);
    }

    @Transactional
    public OpportunityResponse createOpportunity(
            Long actorId,
            String actorEmail,
            String actorRole,
            OpportunityCreateRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        String type = request.type().trim().toUpperCase(Locale.ROOT);
        if (count("select count(*) from opportunity_types where code = ? and is_active = 1", type) == 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_OPPORTUNITY_TYPE",
                    "Select an active opportunity type.");
        }

        Integer departmentId = resolveDepartment(actorId, actorRole, request.departmentId());
        String applyUrl = normalizeOptional(request.applyUrl());
        validateApplyUrl(applyUrl);
        String sourceUrl = normalizeOptional(request.sourceUrl());
        validateApplyUrl(sourceUrl);
        if (Boolean.FALSE.equals(request.adminConfirmed())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "CONFIRMATION_REQUIRED",
                    "Administrator confirmation is required to publish a verified opportunity.");
        }
        String currency = request.currency() == null || request.currency().isBlank()
                ? "INR"
                : request.currency().trim().toUpperCase(Locale.ROOT);
        boolean remote = Boolean.TRUE.equals(request.remote())
                || "REMOTE".equalsIgnoreCase(normalizeOptional(request.workMode()));
        String workMode = normalizeWorkMode(request.workMode(), remote);
        String category = normalizeCategory(request.category());
        String stipendText = normalizeOptional(request.stipendText());
        Boolean paid = resolvePaid(request.paid(), request.stipendAmount(), stipendText);
        boolean active = request.active() == null || Boolean.TRUE.equals(request.active());
        String sourceName = "ADMIN".equals(actorRole) ? "CAMPUS_ADMIN" : "CAMPUS_FACULTY";
        List<String> skills = normalizeSkills(request.skills());

        KeyHolder keyHolder = new GeneratedKeyHolder();
        try {
            jdbc.update(connection -> {
                var statement = connection.prepareStatement("""
                        insert into opportunities (
                            posted_by_user_id, opportunity_type_id, category, department_id,
                            title, company_name, description, eligibility_criteria,
                            location, work_mode, is_remote, stipend_amount, stipend_text,
                            currency, is_paid, duration_months, source_name, source_url,
                            apply_url, application_deadline, published_at, last_verified_at,
                            is_verified, admin_confirmed, is_active
                        ) values (
                            ?, (select opportunity_type_id from opportunity_types
                                where code = ? and is_active = 1),
                            ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                            current_timestamp, current_timestamp, 1, 1, ?
                        )
                        """, Statement.RETURN_GENERATED_KEYS);
                statement.setLong(1, actorId);
                statement.setString(2, type);
                statement.setString(3, category);
                if (departmentId == null) {
                    statement.setNull(4, java.sql.Types.INTEGER);
                } else {
                    statement.setInt(4, departmentId);
                }
                statement.setString(5, request.title().trim());
                statement.setString(6, request.companyName().trim());
                statement.setString(7, normalizeOptional(request.description()));
                statement.setString(8, normalizeOptional(request.eligibilityCriteria()));
                statement.setString(9, normalizeOptional(request.location()));
                statement.setString(10, workMode);
                statement.setBoolean(11, remote);
                if (request.stipendAmount() == null) {
                    statement.setNull(12, java.sql.Types.DECIMAL);
                } else {
                    statement.setBigDecimal(12, request.stipendAmount());
                }
                statement.setString(13, stipendText);
                statement.setString(14, currency);
                if (paid == null) {
                    statement.setNull(15, java.sql.Types.TINYINT);
                } else {
                    statement.setBoolean(15, paid);
                }
                if (request.durationMonths() == null) {
                    statement.setNull(16, java.sql.Types.TINYINT);
                } else {
                    statement.setInt(16, request.durationMonths());
                }
                statement.setString(17, sourceName);
                statement.setString(18, sourceUrl);
                statement.setString(19, applyUrl);
                if (request.applicationDeadline() == null) {
                    statement.setNull(20, java.sql.Types.TIMESTAMP);
                } else {
                    statement.setObject(20, request.applicationDeadline());
                }
                statement.setBoolean(21, active);
                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "OPPORTUNITY_CONFLICT",
                    "This opportunity conflicts with an existing record.");
        }
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return the new opportunity ID.");
        }
        Long opportunityId = generatedId.longValue();
        skillsRepository.replaceForOpportunity(opportunityId, skills);
        auditPort.record(new AuditEvent(
                Objects.requireNonNull(actorId, "actorId must not be null"),
                actorEmail,
                actorRole,
                "ADMIN".equals(actorRole),
                "OPPORTUNITY_CREATED",
                "OPPORTUNITY",
                opportunityId.toString(),
                null,
                Map.of("changedFields", List.of(
                        "type",
                        "title",
                        "companyName",
                        "departmentId",
                        "description",
                        "eligibilityCriteria",
                        "location",
                        "skills",
                        "applicationDeadline")),
                null,
                null));
        return loadOpportunity(opportunityId);
    }

    @Transactional
    public OpportunityResponse updateOpportunity(
            Long actorId,
            String actorEmail,
            String actorRole,
            Long opportunityId,
            OpportunityCreateRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        requireAnyManagedOpportunity(actorId, actorRole, opportunityId);
        String type = request.type().trim().toUpperCase(Locale.ROOT);
        if (count("select count(*) from opportunity_types where code = ? and is_active = 1", type) == 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_OPPORTUNITY_TYPE",
                    "Select an active opportunity type.");
        }
        Integer departmentId = resolveDepartment(actorId, actorRole, request.departmentId());
        String applyUrl = normalizeOptional(request.applyUrl());
        validateApplyUrl(applyUrl);
        String sourceUrl = normalizeOptional(request.sourceUrl());
        validateApplyUrl(sourceUrl);
        String currency = request.currency() == null || request.currency().isBlank()
                ? "INR"
                : request.currency().trim().toUpperCase(Locale.ROOT);
        boolean remote = Boolean.TRUE.equals(request.remote())
                || "REMOTE".equalsIgnoreCase(normalizeOptional(request.workMode()));
        String workMode = normalizeWorkMode(request.workMode(), remote);
        String category = normalizeCategory(request.category());
        String stipendText = normalizeOptional(request.stipendText());
        Boolean paid = resolvePaid(request.paid(), request.stipendAmount(), stipendText);
        List<String> skills = normalizeSkills(request.skills());

        jdbc.update("""
                update opportunities
                set opportunity_type_id = (select opportunity_type_id from opportunity_types
                                           where code = ? and is_active = 1),
                    category = ?,
                    department_id = ?,
                    title = ?,
                    company_name = ?,
                    description = ?,
                    eligibility_criteria = ?,
                    location = ?,
                    work_mode = ?,
                    is_remote = ?,
                    stipend_amount = ?,
                    stipend_text = ?,
                    currency = ?,
                    is_paid = ?,
                    duration_months = ?,
                    source_url = ?,
                    apply_url = ?,
                    application_deadline = ?,
                    last_verified_at = current_timestamp
                where opportunity_id = ?
                """,
                type,
                category,
                departmentId,
                request.title().trim(),
                request.companyName().trim(),
                normalizeOptional(request.description()),
                normalizeOptional(request.eligibilityCriteria()),
                normalizeOptional(request.location()),
                workMode,
                remote,
                request.stipendAmount(),
                stipendText,
                currency,
                paid,
                request.durationMonths(),
                sourceUrl,
                applyUrl,
                request.applicationDeadline(),
                opportunityId);

        skillsRepository.replaceForOpportunity(opportunityId, skills);
        auditPort.record(new AuditEvent(
                actorId,
                actorEmail,
                actorRole,
                "ADMIN".equals(actorRole),
                "OPPORTUNITY_UPDATED",
                "OPPORTUNITY",
                opportunityId.toString(),
                null,
                Map.of("title", request.title().trim()),
                null,
                null));
        return loadOpportunity(opportunityId);
    }

    @Transactional
    public OpportunityResponse updateOpportunityStatus(
            Long actorId,
            String actorEmail,
            String actorRole,
            Long opportunityId,
            boolean active) {
        requireAnyManagedOpportunity(actorId, actorRole, opportunityId);
        jdbc.update("""
                update opportunities
                set is_active = ?,
                    last_verified_at = case when ? = 1 then current_timestamp else last_verified_at end
                where opportunity_id = ?
                """, active ? 1 : 0, active ? 1 : 0, opportunityId);
        auditPort.record(new AuditEvent(
                actorId,
                actorEmail,
                actorRole,
                "ADMIN".equals(actorRole),
                active ? "OPPORTUNITY_ACTIVATED" : "OPPORTUNITY_DEACTIVATED",
                "OPPORTUNITY",
                opportunityId.toString(),
                null,
                Map.of("active", active),
                null,
                null));
        return loadOpportunity(opportunityId);
    }

    @Transactional(readOnly = true)
    public List<ManagedApplicationResponse> listApplications(
            Long actorId, String actorRole, Long opportunityId) {
        requireAnyManagedOpportunity(actorId, actorRole, opportunityId);
        return jdbc.query("""
                select ia.application_id, ia.opportunity_id, o.title as opportunity_title,
                       u.name as student_name, ia.applied_at,
                       case when ias.code = 'APPLIED' then 'SUBMITTED' else ias.code end as status,
                       ia.application_mode, ia.cover_letter, ia.remarks
                from internship_applications ia
                join opportunities o on o.opportunity_id = ia.opportunity_id
                join users u on u.user_id = ia.student_id
                join internship_application_statuses ias
                  on ias.internship_application_status_id = ia.internship_application_status_id
                where ia.opportunity_id = ?
                order by ia.applied_at desc, ia.application_id desc
                """, (rs, row) -> new ManagedApplicationResponse(
                rs.getLong("application_id"),
                rs.getLong("opportunity_id"),
                rs.getString("opportunity_title"),
                rs.getString("student_name"),
                localDateTime(rs, "applied_at"),
                rs.getString("status"),
                rs.getString("application_mode"),
                rs.getString("cover_letter"),
                rs.getString("remarks")), opportunityId);
    }

    @Transactional
    public ManagedApplicationResponse updateApplicationStatus(
            Long actorId,
            String actorEmail,
            String actorRole,
            Long opportunityId,
            Long applicationId,
            ApplicationStatusUpdateRequest request) {
        String requestedStatus = request.status().trim().toUpperCase(Locale.ROOT);
        String databaseStatus = "SUBMITTED".equals(requestedStatus) ? "APPLIED" : requestedStatus;
        List<ApplicationStatusTarget> currentStatuses = jdbc.query("""
                select ias.code, ia.student_id, o.title
                from internship_applications ia
                join opportunities o on o.opportunity_id = ia.opportunity_id
                join internship_application_statuses ias
                  on ias.internship_application_status_id = ia.internship_application_status_id
                where ia.application_id = ?
                  and ia.opportunity_id = ?
                  and (? = 'ADMIN' or o.posted_by_user_id = ?)
                for update
                """, (rs, row) -> new ApplicationStatusTarget(
                        rs.getString("code"), rs.getLong("student_id"), rs.getString("title")),
                applicationId, opportunityId, actorRole, actorId);
        if (currentStatuses.isEmpty()) {
            throw new ResourceNotFoundException(
                    "APPLICATION_NOT_FOUND", "The application was not found.");
        }
        ApplicationStatusTarget current = currentStatuses.getFirst();
        String previousStatus = "APPLIED".equals(current.status())
                ? "SUBMITTED" : current.status();
        if (!previousStatus.equals(requestedStatus)) {
            jdbc.update("""
                    update internship_applications
                    set internship_application_status_id = (
                            select internship_application_status_id
                            from internship_application_statuses
                            where code = ? and is_active = 1),
                        reviewed_by_user_id = ?,
                        reviewed_at = current_timestamp,
                        remarks = ?
                    where application_id = ? and opportunity_id = ?
                    """, databaseStatus, actorId, normalizeOptional(request.remarks()),
                    applicationId, opportunityId);
            auditPort.record(new AuditEvent(
                    actorId,
                    actorEmail,
                    actorRole,
                    "ADMIN".equals(actorRole),
                    "INTERNSHIP_APPLICATION_STATUS_CHANGED",
                    "INTERNSHIP_APPLICATION",
                    applicationId.toString(),
                    Map.of("status", previousStatus),
                    Map.of("status", requestedStatus),
                    null,
                    null));
            notificationEventPort.create(new NotificationEvent(
                    "application:" + applicationId + ":" + requestedStatus
                            + ":student:" + current.studentId(),
                    current.studentId(),
                    NotificationKind.INTERNSHIP,
                    "Application status updated",
                    "Your application for " + current.opportunityTitle()
                            + " is now "
                            + requestedStatus.replace('_', ' ').toLowerCase(Locale.ROOT) + ".",
                    "INTERNSHIP_APPLICATION",
                    applicationId,
                    "/student/applications",
                    NotificationEmailTemplate.INTERNSHIP_APPLICATION,
                    "View application",
                    Map.of(
                            "Opportunity", current.opportunityTitle(),
                            "Status", requestedStatus.replace('_', ' '))));
        }
        return jdbc.queryForObject("""
                select ia.application_id, ia.opportunity_id, o.title as opportunity_title,
                       u.name as student_name, ia.applied_at,
                       case when ias.code = 'APPLIED' then 'SUBMITTED' else ias.code end as status,
                       ia.application_mode, ia.cover_letter, ia.remarks
                from internship_applications ia
                join opportunities o on o.opportunity_id = ia.opportunity_id
                join users u on u.user_id = ia.student_id
                join internship_application_statuses ias
                  on ias.internship_application_status_id = ia.internship_application_status_id
                where ia.application_id = ? and ia.opportunity_id = ?
                """, (rs, row) -> new ManagedApplicationResponse(
                rs.getLong("application_id"),
                rs.getLong("opportunity_id"),
                rs.getString("opportunity_title"),
                rs.getString("student_name"),
                localDateTime(rs, "applied_at"),
                rs.getString("status"),
                rs.getString("application_mode"),
                rs.getString("cover_letter"),
                rs.getString("remarks")), applicationId, opportunityId);
    }

    private Integer resolveDepartment(Long actorId, String actorRole, Integer requestedDepartmentId) {
        if ("FACULTY".equals(actorRole)) {
            List<Integer> departments = jdbc.query("""
                    select fp.department_id
                    from faculty_profiles fp
                    join users u on u.user_id = fp.user_id
                    join roles r on r.role_id = u.role_id
                    join account_statuses ast on ast.account_status_id = u.account_status_id
                    join departments d on d.department_id = fp.department_id
                    where fp.user_id = ? and fp.is_active = 1
                      and r.code = 'FACULTY' and ast.code = 'ACTIVE' and d.is_active = 1
                    """, (rs, row) -> rs.getInt(1), actorId);
            if (departments.isEmpty()) {
                throw new ResourceNotFoundException(
                        "FACULTY_PROFILE_NOT_FOUND",
                        "An active faculty profile is required to post an opportunity.");
            }
            Integer facultyDepartmentId = departments.getFirst();
            if (requestedDepartmentId != null && !requestedDepartmentId.equals(facultyDepartmentId)) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        "OPPORTUNITY_DEPARTMENT_FORBIDDEN",
                        "Faculty may post opportunities only for their own department.");
            }
            return facultyDepartmentId;
        }
        if (requestedDepartmentId != null
                && count("""
                        select count(*) from departments
                        where department_id = ? and is_active = 1
                        """, requestedDepartmentId) == 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_OPPORTUNITY_DEPARTMENT",
                    "Select an active department.");
        }
        return requestedDepartmentId;
    }

    private void requireAnyManagedOpportunity(Long actorId, String actorRole, Long opportunityId) {
        if (count("""
                select count(*) from opportunities
                where opportunity_id = ?
                  and (? = 'ADMIN' or posted_by_user_id = ?)
                """, opportunityId, actorRole, actorId) == 0) {
            throw new ResourceNotFoundException(
                    "OPPORTUNITY_NOT_FOUND", "The opportunity was not found.");
        }
    }

    private OpportunityResponse loadOpportunity(Long opportunityId) {
        OpportunityResponse opportunity = jdbc.queryForObject(
                OpportunityRowSupport.SELECT_COLUMNS + " where o.opportunity_id = ?",
                OpportunityRowSupport::mapRow,
                opportunityId);
        return OpportunityRowSupport.withSkills(List.of(opportunity), skillsRepository).getFirst();
    }

    private String normalizeWorkMode(String workMode, boolean remote) {
        if (workMode != null && !workMode.isBlank()) {
            String upper = workMode.trim().toUpperCase(Locale.ROOT);
            if ("REMOTE".equals(upper) || "HYBRID".equals(upper) || "ONSITE".equals(upper)) {
                return upper;
            }
        }
        return remote ? "REMOTE" : "ONSITE";
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "GENERAL";
        }
        String normalized = category.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_]+", "_");
        return normalized.length() > 40 ? normalized.substring(0, 40) : normalized;
    }

    private Boolean resolvePaid(Boolean paid, java.math.BigDecimal amount, String stipendText) {
        if (paid != null) {
            return paid;
        }
        if (amount != null) {
            return amount.compareTo(java.math.BigDecimal.ZERO) > 0;
        }
        if (stipendText != null && stipendText.toLowerCase(Locale.ROOT).contains("unpaid")) {
            return Boolean.FALSE;
        }
        return null;
    }

    private LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        java.sql.Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }

    private long count(String sql, Object... args) {
        Long result = jdbc.queryForObject(sql, Long.class, args);
        return result == null ? 0 : result;
    }

    private List<String> normalizeSkills(List<String> skills) {
        if (skills == null) {
            return List.of();
        }
        return skills.stream()
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .distinct()
                .toList();
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void validateApplyUrl(String value) {
        if (value == null) {
            return;
        }
        try {
            URI uri = URI.create(value);
            if (!("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null) {
                throw new IllegalArgumentException("Invalid application URL.");
            }
        } catch (IllegalArgumentException exception) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_APPLICATION_URL",
                    "The application link must be a valid HTTP or HTTPS URL.");
        }
    }

    private record ApplicationStatusTarget(
            String status, Long studentId, String opportunityTitle) {
    }
}
