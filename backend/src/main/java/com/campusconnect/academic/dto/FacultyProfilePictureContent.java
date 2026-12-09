package com.campusconnect.academic.dto;

public record FacultyProfilePictureContent(String mediaType, byte[] imageData) {

    public FacultyProfilePictureContent {
        imageData = imageData.clone();
    }

    @Override
    public byte[] imageData() {
        return imageData.clone();
    }
}
