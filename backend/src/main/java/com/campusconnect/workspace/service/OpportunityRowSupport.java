package com.campusconnect.workspace.service;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.campusconnect.workspace.dto.OpportunityResponse;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;

final class OpportunityRowSupport {

    static final String SELECT_COLUMNS = """
            select o.opportunity_id, ot.code as type, o.category, o.title, o.company_name,
                   o.company_logo_url, o.department_id, d.name as department_name,
                   o.description, o.eligibility_criteria, o.location, o.work_mode, o.is_remote,
                   o.stipend_amount, o.stipend_text, o.currency, o.is_paid, o.duration_months,
                   o.source_name, o.source_url, o.apply_url, o.published_at, o.last_verified_at,
                   o.application_deadline, o.is_verified, o.is_active
            from opportunities o
            join opportunity_types ot on ot.opportunity_type_id = o.opportunity_type_id
            left join departments d on d.department_id = o.department_id
            """;

    private OpportunityRowSupport() {
    }

    static OpportunityResponse mapRow(ResultSet rs, int row) throws SQLException {
        int dept = rs.getInt("department_id");
        Integer departmentId = rs.wasNull() ? null : dept;
        int dur = rs.getInt("duration_months");
        Integer durationMonths = rs.wasNull() ? null : dur;
        int paidVal = rs.getInt("is_paid");
        Boolean paid = rs.wasNull() ? null : paidVal != 0;
        boolean remote = rs.getBoolean("is_remote");
        String workMode = rs.getString("work_mode");
        if (workMode == null || workMode.isBlank()) {
            workMode = remote ? "REMOTE" : "ONSITE";
        }
        String applyUrl = rs.getString("apply_url");
        LocalDateTime deadline = localDateTime(rs, "application_deadline");
        boolean active = rs.getBoolean("is_active");
        boolean expired = !active || (deadline != null && deadline.isBefore(LocalDateTime.now()));
        BigDecimal stipendAmount = rs.getBigDecimal("stipend_amount");
        return new OpportunityResponse(
                rs.getLong("opportunity_id"),
                rs.getString("type"),
                rs.getString("category"),
                rs.getString("title"),
                rs.getString("company_name"),
                rs.getString("company_logo_url"),
                departmentId,
                rs.getString("department_name"),
                rs.getString("description"),
                rs.getString("eligibility_criteria"),
                rs.getString("location"),
                workMode,
                remote,
                stipendAmount,
                rs.getString("stipend_text"),
                rs.getString("currency"),
                paid,
                durationMonths,
                rs.getString("source_name"),
                rs.getString("source_url"),
                applyUrl,
                localDateTime(rs, "published_at"),
                localDateTime(rs, "last_verified_at"),
                deadline,
                rs.getBoolean("is_verified"),
                active,
                expired,
                applyUrl != null && !applyUrl.isBlank(),
                List.of());
    }

    static List<OpportunityResponse> withSkills(
            List<OpportunityResponse> opportunities,
            OpportunitySkillsRepository skillsRepository) {
        if (opportunities.isEmpty()) {
            return opportunities;
        }
        Map<Long, List<String>> skills = skillsRepository.findByOpportunityIds(
                opportunities.stream().map(OpportunityResponse::opportunityId).toList());
        return opportunities.stream()
                .map(o -> new OpportunityResponse(
                        o.opportunityId(),
                        o.type(),
                        o.category(),
                        o.title(),
                        o.companyName(),
                        o.companyLogoUrl(),
                        o.departmentId(),
                        o.departmentName(),
                        o.description(),
                        o.eligibilityCriteria(),
                        o.location(),
                        o.workMode(),
                        o.remote(),
                        o.stipendAmount(),
                        o.stipendText(),
                        o.currency(),
                        o.paid(),
                        o.durationMonths(),
                        o.sourceName(),
                        o.sourceUrl(),
                        o.applyUrl(),
                        o.publishedAt(),
                        o.lastVerifiedAt(),
                        o.applicationDeadline(),
                        o.verified(),
                        o.active(),
                        o.expired(),
                        o.externalApplication(),
                        skills.getOrDefault(o.opportunityId(), List.of())))
                .toList();
    }

    static LocalDateTime localDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
    }
}
