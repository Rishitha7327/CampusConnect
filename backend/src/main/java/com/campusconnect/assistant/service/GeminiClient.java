package com.campusconnect.assistant.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final String apiKey;
    private final String model;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeminiClient(
            @Value("${campusconnect.assistant.gemini-api-key:${GEMINI_API_KEY:}}") String apiKey,
            @Value("${campusconnect.assistant.gemini-model:gemini-flash-lite-latest}") String model) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null || model.isBlank() ? "gemini-flash-lite-latest" : model.trim();
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.objectMapper = new ObjectMapper();
        log.info("GeminiClient initialized: configured={}, model={}", !this.apiKey.isBlank(), this.model);
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public String generate(String systemInstruction, String userPrompt) {
        return generateWithFile(systemInstruction, userPrompt, null, null);
    }

    public String generateWithFile(
            String systemInstruction, String userPrompt, String base64Data, String mimeType) {
        if (!isConfigured()) {
            return null;
        }
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                    + model + ":generateContent?key=" + apiKey;
            List<Map<String, Object>> parts = new java.util.ArrayList<>();
            if (base64Data != null && !base64Data.isBlank()
                    && mimeType != null && !mimeType.isBlank()) {
                parts.add(Map.of(
                        "inline_data", Map.of(
                                "mime_type", mimeType,
                                "data", base64Data)));
            }
            parts.add(Map.of("text", userPrompt));
            Map<String, Object> payload = Map.of(
                    "system_instruction", Map.of(
                            "parts", List.of(Map.of("text", systemInstruction))),
                    "contents", List.of(Map.of(
                            "role", "user",
                            "parts", parts)),
                    "generationConfig", Map.of(
                            "temperature", 0.5,
                            "maxOutputTokens", 900));
            String json = objectMapper.writeValueAsString(payload);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Gemini API returned HTTP {}: {}", response.statusCode(), response.body());
                return null;
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode textNode = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            return textNode.isMissingNode() || textNode.isNull() ? null : textNode.asText();
        } catch (Exception ex) {
            log.warn("Gemini API call failed: {}", ex.getMessage());
            return null;
        }
    }
}
