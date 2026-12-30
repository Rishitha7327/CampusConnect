package com.campusconnect.assistant.dto;

import java.time.LocalDateTime;

public record KnowledgeDocumentResponse(
        Long documentId,
        String title,
        String fileName,
        String mimeType,
        String uploadedByName,
        LocalDateTime createdAt) {
}
