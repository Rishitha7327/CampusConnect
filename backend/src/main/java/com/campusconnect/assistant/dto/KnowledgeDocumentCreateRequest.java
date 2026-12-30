package com.campusconnect.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeDocumentCreateRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 255) String fileName,
        @Size(max = 120) String mimeType,
        @Size(max = 15000) String contentText) {
}
