package com.campusconnect.profile.dto;

public record AdminStudentDetailsResponse(
        Long userId,
        StudentProfileResponse profile) {
}
