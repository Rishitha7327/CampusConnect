package com.campusconnect.placement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.campusconnect.assistant.service.GeminiClient;
import com.campusconnect.placement.dto.PlacementAnalyzeRequest;
import com.campusconnect.placement.dto.PlacementAnalyzeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class PlacementServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final GeminiClient geminiClient = new GeminiClient("", "gemini-flash-lite-latest");
    private final PlacementService service = new PlacementService(jdbc, geminiClient);

    @Test
    void extractsSkillsFromBothExplicitListAndResumeText() {
        PlacementAnalyzeResponse response = service.analyze(
                2L,
                new PlacementAnalyzeRequest(
                        "Built REST APIs using Spring Boot, MySQL, and Docker.",
                        "React, Java",
                        8.4));

        assertThat(response.detectedSkills())
                .contains("react", "java", "spring boot", "mysql", "docker", "rest", "api");
        assertThat(response.feedbackMode()).isEqualTo("rule-based");
        assertThat(response.aiFeedback()).contains("8.4");
    }
}
