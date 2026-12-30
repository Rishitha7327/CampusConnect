package com.campusconnect.assistant.controller;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import com.campusconnect.assistant.dto.KnowledgeDocumentCreateRequest;
import com.campusconnect.assistant.dto.KnowledgeDocumentResponse;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant/documents")
@Validated
public class KnowledgeDocumentController {

    private final JdbcTemplate jdbc;

    public KnowledgeDocumentController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<List<KnowledgeDocumentResponse>> list(
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        List<KnowledgeDocumentResponse> rows = jdbc.query("""
                select d.document_id, d.title, d.file_name, d.mime_type,
                       u.name as uploaded_by_name, d.created_at
                from assistant_knowledge_documents d
                join users u on u.user_id = d.uploaded_by_user_id
                order by d.created_at desc
                limit 50
                """, (rs, rowNum) -> {
            Timestamp ts = rs.getTimestamp("created_at");
            return new KnowledgeDocumentResponse(
                    rs.getLong("document_id"),
                    rs.getString("title"),
                    rs.getString("file_name"),
                    rs.getString("mime_type"),
                    rs.getString("uploaded_by_name"),
                    ts == null ? LocalDateTime.now() : ts.toLocalDateTime());
        });
        return ApiResponse.of(rows, requestId);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<KnowledgeDocumentResponse> create(
            @Valid @RequestBody KnowledgeDocumentCreateRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long userId = authenticatedUserId(jwt);
        String mime = request.mimeType() == null || request.mimeType().isBlank()
                ? "application/octet-stream"
                : request.mimeType().trim();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var ps = connection.prepareStatement("""
                    insert into assistant_knowledge_documents
                        (title, file_name, mime_type, content_text, uploaded_by_user_id)
                    values (?, ?, ?, ?, ?)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, request.title().trim());
            ps.setString(2, request.fileName().trim());
            ps.setString(3, mime);
            ps.setString(4, request.contentText());
            ps.setLong(5, userId);
            return ps;
        }, keyHolder);
        long id = keyHolder.getKey() == null ? 0L : keyHolder.getKey().longValue();
        String uploader = jdbc.queryForObject("select name from users where user_id = ?", String.class, userId);
        return ApiResponse.of(new KnowledgeDocumentResponse(
                id, request.title().trim(), request.fileName().trim(), mime,
                uploader == null ? "Admin" : uploader, LocalDateTime.now()), requestId);
    }

    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Void> delete(
            @PathVariable @Positive Long documentId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        jdbc.update("delete from assistant_knowledge_documents where document_id = ?", documentId);
        return ApiResponse.of(null, requestId);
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
