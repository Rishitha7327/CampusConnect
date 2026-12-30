package com.campusconnect.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AssistantChatRequest(
        @NotBlank @Size(max = 1000) String question,
        @Pattern(regexp = "^(en|te)$") String language) {

    public String resolvedLanguage() {
        return language == null || language.isBlank() ? "en" : language;
    }
}
