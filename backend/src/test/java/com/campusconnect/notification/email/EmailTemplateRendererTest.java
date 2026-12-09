package com.campusconnect.notification.email;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class EmailTemplateRendererTest {

    private final EmailTemplateRenderer renderer = new EmailTemplateRenderer(
            new EmailTemplateConfiguration().emailHtmlTemplateEngine(),
            "https://campus.example.test/");

    @Test
    void rendersEveryTemplateWithSharedBrandingAndFrontendLink() {
        EmailPayload payload = new EmailPayload(
                "student@example.test",
                "<img src=x onerror=alert(1)>",
                "Campus update",
                "Your meeting changed.",
                "View details",
                "https://campus.example.test/meetings/42",
                Map.of("When", "Tomorrow"));

        for (EmailTemplateType type : EmailTemplateType.values()) {
            RenderedEmail rendered = renderer.render(type, payload);
            assertThat(rendered.subject()).isEqualTo(type.subject());
            assertThat(rendered.html())
                    .contains("CampusConnect", "https://campus.example.test")
                    .contains("&lt;img")
                    .doesNotContain("<img src=x");
            assertThat(rendered.text())
                    .contains("CampusConnect", payload.title(), payload.message())
                    .contains(payload.actionUrl(), "https://campus.example.test");
        }
    }
}
