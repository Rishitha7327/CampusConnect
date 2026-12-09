package com.campusconnect.profile.entity;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_profile_pictures")
public class StudentProfilePicture {

    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "media_type", nullable = false, length = 32)
    private String mediaType;

    @Lob
    @Column(name = "image_data", nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] imageData;

    protected StudentProfilePicture() {
    }

    public StudentProfilePicture(Long userId, String mediaType, byte[] imageData) {
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        replace(mediaType, imageData);
    }

    public Long getUserId() {
        return userId;
    }

    public String getMediaType() {
        return mediaType;
    }

    public byte[] getImageData() {
        return imageData.clone();
    }

    public void replace(String mediaType, byte[] imageData) {
        this.mediaType = Objects.requireNonNull(mediaType, "mediaType must not be null");
        this.imageData = Objects.requireNonNull(imageData, "imageData must not be null").clone();
    }
}
