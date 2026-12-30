package com.campusconnect.messaging.controller;

import java.util.List;

import com.campusconnect.common.dto.ApiResponse;
import com.campusconnect.common.exception.ApiException;
import com.campusconnect.common.filter.RequestIdFilter;
import com.campusconnect.messaging.dto.ChatContactResponse;
import com.campusconnect.messaging.dto.ChatMessageResponse;
import com.campusconnect.messaging.dto.GroupMessageResponse;
import com.campusconnect.messaging.dto.SendGroupMessageRequest;
import com.campusconnect.messaging.dto.SendMessageRequest;
import com.campusconnect.messaging.service.MessagingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/messages")
@Validated
public class MessagingController {

    private final MessagingService service;

    public MessagingController(MessagingService service) {
        this.service = service;
    }

    @GetMapping("/contacts")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<List<ChatContactResponse>> contacts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        Long userId = authenticatedUserId(jwt);
        String role = jwt.getClaimAsString("role");
        service.heartbeat(userId);
        return ApiResponse.of(service.listContacts(userId, role), requestId);
    }

    @GetMapping("/conversation/{otherUserId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<List<ChatMessageResponse>> conversation(
            @PathVariable @Positive Long otherUserId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.getConversation(authenticatedUserId(jwt), otherUserId), requestId);
    }

    @PostMapping("/send")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<ChatMessageResponse> send(
            @Valid @RequestBody SendMessageRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.sendMessage(authenticatedUserId(jwt), request), requestId);
    }

    @PostMapping("/heartbeat")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<Void> heartbeat(
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        service.heartbeat(authenticatedUserId(jwt));
        return ApiResponse.of(null, requestId);
    }

    @GetMapping("/groups/{departmentId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<List<GroupMessageResponse>> groupMessages(
            @PathVariable @Positive Integer departmentId,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(service.listGroupMessages(departmentId), requestId);
    }

    @PostMapping("/groups/send")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY', 'ADMIN')")
    public ApiResponse<GroupMessageResponse> sendGroupMessage(
            @Valid @RequestBody SendGroupMessageRequest request,
            @AuthenticationPrincipal Jwt jwt,
            @RequestAttribute(RequestIdFilter.REQUEST_ID_ATTRIBUTE) String requestId) {
        return ApiResponse.of(
                service.sendGroupMessage(authenticatedUserId(jwt), jwt.getClaimAsString("role"), request),
                requestId);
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
