package com.campusconnect.assistant.dto;

import java.util.List;

public record AssistantChatResponse(
        String answer,
        String language,
        String mode,
        List<AssistantSource> sources) {
}
