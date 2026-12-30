package com.campusconnect.assistant.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.campusconnect.assistant.dto.AssistantChatRequest;
import com.campusconnect.assistant.dto.AssistantChatResponse;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class CampusAssistantServiceTest {

    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CampusAssistantService service = new CampusAssistantService(jdbc);

    @Test
    void answersMeetingProcedureQuestionsInEnglishWithCitations() {
        AssistantChatResponse response = service.answer(
                2L,
                "STUDENT",
                new AssistantChatRequest("How do I reschedule a meeting?", "en"));

        assertThat(response.language()).isEqualTo("en");
        assertThat(response.sources()).isNotEmpty();
        assertThat(response.sources().getFirst().path()).isEqualTo("/student/communication");
        assertThat(response.answer()).contains("STUDENT");
    }

    @Test
    void answersMeetingProcedureQuestionsInTelugu() {
        AssistantChatResponse response = service.answer(
                13L,
                "FACULTY",
                new AssistantChatRequest("మీటింగ్ ఎలా మార్చాలి?", "te"));

        assertThat(response.language()).isEqualTo("te");
        assertThat(response.sources().getFirst().path()).isEqualTo("/faculty/meetings");
        assertThat(response.answer()).contains("FACULTY");
    }
}
