package com.campusconnect.assistant.controller;

import com.campusconnect.assistant.dto.AssistantChatRequest;
import com.campusconnect.assistant.dto.AssistantChatResponse;
import com.campusconnect.assistant.service.CampusAssistantService;
import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant")
@Validated
public class CampusAssistantController {

    private final CampusAssistantService service;

    public CampusAssistantController(CampusAssistantService service) {
        this.service = service;
    }

    @PostMapping("/chat")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<AssistantChatResponse> chat(
            @Valid @RequestBody AssistantChatRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long userId = authenticatedUserId(jwt);
        String role = jwt.getClaimAsString("role");
        return ApiResponse.of(service.answer(userId, role, request), requestId);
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
