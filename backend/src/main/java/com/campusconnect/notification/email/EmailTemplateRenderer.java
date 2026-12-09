package com.campusconnect.notification.email;

import java.util.Map;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Component
@Profile("!local-no-mail")
public class EmailTemplateRenderer {

    private final TemplateEngine htmlTemplateEngine;
    private final String frontendBaseUrl;

    public EmailTemplateRenderer(
            @Qualifier("emailHtmlTemplateEngine") TemplateEngine htmlTemplateEngine,
            @Value("${campusconnect.frontend-base-url}") String frontendBaseUrl) {
        this.htmlTemplateEngine = htmlTemplateEngine;
        this.frontendBaseUrl = frontendBaseUrl.replaceAll("/+$", "");
    }

    public RenderedEmail render(EmailTemplateType templateType, EmailPayload payload) {
        Context context = new Context();
        context.setVariables(Map.of(
                "recipientName", payload.recipientName(),
                "title", payload.title(),
                "message", payload.message(),
                "actionLabel", payload.actionLabel() == null ? "" : payload.actionLabel(),
                "actionUrl", payload.actionUrl() == null ? "" : payload.actionUrl(),
                "details", payload.details(),
                "hasDetails", !payload.details().isEmpty(),
                "homeUrl", frontendBaseUrl,
                "templateLabel", templateType.name().replace('_', ' ').toLowerCase(Locale.ROOT)));
        String html = htmlTemplateEngine.process(
                "emails/" + templateType.templateName(), context);

        StringBuilder text = new StringBuilder("CampusConnect\n\n")
                .append(payload.title())
                .append("\n\nHello ")
                .append(payload.recipientName())
                .append(",\n\n")
                .append(payload.message());
        payload.details().forEach((label, value) ->
                text.append("\n").append(label).append(": ").append(value));
        if (payload.actionUrl() != null && !payload.actionUrl().isBlank()) {
            text.append("\n\n")
                    .append(payload.actionLabel() == null ? "Open CampusConnect" : payload.actionLabel())
                    .append(": ")
                    .append(payload.actionUrl());
        }
        text.append("\n\nOpen CampusConnect: ")
                .append(frontendBaseUrl)
                .append("\n\nThe CampusConnect Team");
        return new RenderedEmail(templateType.subject(), text.toString(), html);
    }
}

record RenderedEmail(String subject, String text, String html) {
}
