package com.campusconnect.workspace.provider;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class RemotiveInternshipProvider implements InternshipProvider {

    public static final String SOURCE_NAME = "REMOTIVE";
    private static final String DEFAULT_URL = "https://remotive.com/api/remote-jobs?search=intern";

    private final RestClient restClient;
    private final boolean enabled;
    private final String apiUrl;

    public RemotiveInternshipProvider(
            @Value("${campusconnect.internships.remotive.enabled:true}") boolean enabled,
            @Value("${campusconnect.internships.remotive.url:" + DEFAULT_URL + "}") String apiUrl) {
        this.enabled = enabled;
        this.apiUrl = apiUrl;
        this.restClient = InternshipFilterSupport.buildRestClient(5000, 12000);
    }

    @Override
    public String providerName() {
        return SOURCE_NAME;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public List<RawExternalListing> fetchRawListings() {
        if (!enabled) {
            return List.of();
        }
        RemotiveResponse response = InternshipFilterSupport.executeWithRetry(
                () -> restClient.get().uri(apiUrl).retrieve().body(RemotiveResponse.class),
                2);
        if (response == null || response.jobs() == null) {
            return List.of();
        }
        List<RawExternalListing> results = new ArrayList<>();
        for (RemotiveJob job : response.jobs()) {
            if (job == null) {
                continue;
            }
            results.add(new RawExternalListing(
                    SOURCE_NAME,
                    job.id() == null ? null : String.valueOf(job.id()),
                    job.title(),
                    job.companyName(),
                    job.companyLogo(),
                    normalizeCategory(job.category()),
                    job.description(),
                    job.candidateRequiredLocation(),
                    true,
                    job.jobType() == null ? List.of() : List.of(job.jobType()),
                    null,
                    job.salary(),
                    "USD",
                    null,
                    job.url(),
                    job.url(),
                    parseDateTime(job.publicationDate()),
                    null,
                    job.tags()));
        }
        return results;
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank()) {
            return "GENERAL";
        }
        String normalized = category.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
        return normalized.length() > 40 ? normalized.substring(0, 40) : normalized;
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RemotiveResponse(List<RemotiveJob> jobs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RemotiveJob(
            Long id,
            String url,
            String title,
            @JsonProperty("company_name") String companyName,
            @JsonProperty("company_logo") String companyLogo,
            String category,
            List<String> tags,
            @JsonProperty("job_type") String jobType,
            @JsonProperty("publication_date") String publicationDate,
            @JsonProperty("candidate_required_location") String candidateRequiredLocation,
            String salary,
            String description) {
    }
}
