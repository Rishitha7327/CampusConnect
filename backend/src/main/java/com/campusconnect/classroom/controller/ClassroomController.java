package com.campusconnect.classroom.controller;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/classroom")
@Validated
public class ClassroomController {

    private final JdbcTemplate jdbc;

    public ClassroomController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record CreateAssignmentRequest(
            @NotBlank @Size(max = 120) String subject,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 4000) String description,
            LocalDate dueDate,
            @Min(1) @Max(1000) Integer maxMarks) {
    }

    public record SubmitWorkRequest(
            @Size(max = 4000) String answerText,
            @Size(max = 255) String fileName,
            @Size(max = 120) String fileMime,
            String fileBase64) {
    }

    public record GradeRequest(
            @Min(0) @Max(1000) Integer marks,
            @Size(max = 500) String feedback) {
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listAssignments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long userId = authenticatedUserId(jwt);
        List<Map<String, Object>> rows = jdbc.query("""
                select a.assignment_id, a.faculty_id, u.name as faculty_name,
                       a.subject, a.title, a.description, a.due_date, a.max_marks, a.created_at,
                       s.submission_id, s.marks, s.feedback, s.submitted_at,
                       (select count(*) from classroom_submissions cs where cs.assignment_id = a.assignment_id) as submission_count
                from classroom_assignments a
                join users u on u.user_id = a.faculty_id
                left join classroom_submissions s on s.assignment_id = a.assignment_id and s.student_id = ?
                order by a.created_at desc
                limit 100
                """, (rs, rowNum) -> {
            Date due = rs.getDate("due_date");
            Timestamp created = rs.getTimestamp("created_at");
            Timestamp submitted = rs.getTimestamp("submitted_at");
            Long subId = rs.getObject("submission_id", Long.class);
            Integer marks = rs.getObject("marks", Integer.class);
            String status = subId == null ? "PENDING" : (marks != null ? "GRADED" : "SUBMITTED");
            return new java.util.LinkedHashMap<>(Map.ofEntries(
                    Map.entry("assignmentId", rs.getLong("assignment_id")),
                    Map.entry("facultyId", rs.getLong("faculty_id")),
                    Map.entry("facultyName", rs.getString("faculty_name")),
                    Map.entry("subject", rs.getString("subject")),
                    Map.entry("title", rs.getString("title")),
                    Map.entry("description", rs.getString("description") == null ? "" : rs.getString("description")),
                    Map.entry("dueDate", due == null ? "" : due.toLocalDate().toString()),
                    Map.entry("maxMarks", rs.getInt("max_marks")),
                    Map.entry("createdAt", created == null ? LocalDateTime.now().toString() : created.toLocalDateTime().toString()),
                    Map.entry("myStatus", status),
                    Map.entry("myMarks", marks == null ? "" : marks),
                    Map.entry("myFeedback", rs.getString("feedback") == null ? "" : rs.getString("feedback")),
                    Map.entry("submittedAt", submitted == null ? "" : submitted.toLocalDateTime().toString()),
                    Map.entry("submissionCount", rs.getInt("submission_count"))));
        }, userId);
        return ApiResponse.of(rows, requestId);
    }

    @PostMapping("/assignments")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ApiResponse<Map<String, Object>> createAssignment(
            @Valid @RequestBody CreateAssignmentRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long facultyId = authenticatedUserId(jwt);
        int maxMarks = request.maxMarks() == null ? 100 : request.maxMarks();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    insert into classroom_assignments
                        (faculty_id, subject, title, description, due_date, max_marks)
                    values (?, ?, ?, ?, ?, ?)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, facultyId);
            ps.setString(2, request.subject().trim());
            ps.setString(3, request.title().trim());
            ps.setString(4, request.description());
            if (request.dueDate() == null) ps.setNull(5, java.sql.Types.DATE);
            else ps.setDate(5, Date.valueOf(request.dueDate()));
            ps.setInt(6, maxMarks);
            return ps;
        }, keyHolder);
        long id = keyHolder.getKey() == null ? 0L : keyHolder.getKey().longValue();
        return ApiResponse.of(Map.of("assignmentId", id, "title", request.title().trim()), requestId);
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public ApiResponse<Map<String, Object>> submitWork(
            @PathVariable @Positive Long assignmentId,
            @Valid @RequestBody SubmitWorkRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long studentId = authenticatedUserId(jwt);
        jdbc.update("""
                insert into classroom_submissions
                    (assignment_id, student_id, answer_text, file_name, file_mime, file_base64)
                values (?, ?, ?, ?, ?, ?)
                on duplicate key update
                    answer_text = values(answer_text),
                    file_name = values(file_name),
                    file_mime = values(file_mime),
                    file_base64 = values(file_base64),
                    submitted_at = current_timestamp
                """, assignmentId, studentId, request.answerText(),
                request.fileName(), request.fileMime(), request.fileBase64());
        return ApiResponse.of(Map.of("assignmentId", assignmentId, "status", "SUBMITTED"), requestId);
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ApiResponse<List<Map<String, Object>>> listSubmissions(
            @PathVariable @Positive Long assignmentId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        List<Map<String, Object>> rows = jdbc.query("""
                select s.submission_id, s.assignment_id, s.student_id, u.name as student_name,
                       s.answer_text, s.file_name, s.file_mime, s.file_base64,
                       s.marks, s.feedback, s.submitted_at
                from classroom_submissions s
                join users u on u.user_id = s.student_id
                where s.assignment_id = ?
                order by s.submitted_at desc
                """, (rs, rowNum) -> {
            Timestamp submitted = rs.getTimestamp("submitted_at");
            Integer marks = rs.getObject("marks", Integer.class);
            return new java.util.LinkedHashMap<>(Map.ofEntries(
                    Map.entry("submissionId", rs.getLong("submission_id")),
                    Map.entry("studentName", rs.getString("student_name")),
                    Map.entry("answerText", rs.getString("answer_text") == null ? "" : rs.getString("answer_text")),
                    Map.entry("fileName", rs.getString("file_name") == null ? "" : rs.getString("file_name")),
                    Map.entry("fileMime", rs.getString("file_mime") == null ? "" : rs.getString("file_mime")),
                    Map.entry("fileBase64", rs.getString("file_base64") == null ? "" : rs.getString("file_base64")),
                    Map.entry("marks", marks == null ? "" : marks),
                    Map.entry("feedback", rs.getString("feedback") == null ? "" : rs.getString("feedback")),
                    Map.entry("submittedAt", submitted == null ? "" : submitted.toLocalDateTime().toString())));
        }, assignmentId);
        return ApiResponse.of(rows, requestId);
    }

    @PostMapping("/submissions/{submissionId}/grade")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ApiResponse<Map<String, Object>> gradeSubmission(
            @PathVariable @Positive Long submissionId,
            @Valid @RequestBody GradeRequest request,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        jdbc.update("""
                update classroom_submissions
                set marks = ?, feedback = ?
                where submission_id = ?
                """, request.marks(), request.feedback(), submissionId);
        return ApiResponse.of(Map.of("submissionId", submissionId, "status", "GRADED"), requestId);
    }

    private Long authenticatedUserId(Jwt jwt) {
        try {
            long userId = Long.parseLong(jwt.getSubject());
            if (userId <= 0) {
                throw new NumberFormatException("subject must be positive");
            }
            return userId;
        } catch (NumberFormatException exception) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_AUTHENTICATED_USER",
                    "The authenticated user identifier is invalid.");
        }
    }
}
