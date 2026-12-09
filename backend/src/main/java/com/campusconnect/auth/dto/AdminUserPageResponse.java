package com.campusconnect.auth.dto;

import java.util.List;

public record AdminUserPageResponse(
        List<AdminUserResponse> users,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public AdminUserPageResponse {
        users = List.copyOf(users);
    }
}
