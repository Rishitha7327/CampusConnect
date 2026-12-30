package com.campusconnect.placement.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

public record PlacementAnalyzeRequest(
        @Size(max = 10000) String resumeText,
        @Size(max = 2000) String skills,
        @DecimalMin("0.0") @DecimalMax("10.0") Double cgpa,
        String fileBase64,
        @Size(max = 120) String fileMimeType,
        @Size(max = 255) String fileName) {

    public PlacementAnalyzeRequest(String resumeText, String skills, Double cgpa) {
        this(resumeText, skills, cgpa, null, null, null);
    }
}
