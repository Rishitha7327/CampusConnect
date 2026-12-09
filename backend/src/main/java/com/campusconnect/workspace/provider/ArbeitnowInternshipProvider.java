package com.campusconnect.workspace.provider;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ArbeitnowInternshipProvider implements InternshipProvider {

    public static final String SOURCE_NAME = "ARBEITNOW";
    private static final String DEFAULT_URL = "https://www.arbeitnow.com/api/job-board-api";

    private final RestClient restClient;
    private final boolean enabled;
    private final String apiUrl;

    public ArbeitnowInternshipProvider(
            @Value("${campusconnect.internships.arbeitnow.enabled:true}") boolean enabled,
            @Value("${campusconnect.internships.arbeitnow.url:" + DEFAULT_URL + "}") String apiUrl) {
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
        ArbeitnowResponse response = InternshipFilterSupport.executeWithRetry(
                () -> restClient.get().uri(apiUrl).retrieve().body(ArbeitnowResponse.class),
                2);
        if (response == null || response.data() == null) {
            return List.of();
        }
        List<RawExternalListing> results = new ArrayList<>();
        for (ArbeitnowJob job : response.data()) {
            if (job == null) {
                continue;
            }
            LocalDateTime publishedAt = job.createdAt() == null ? null
                    : LocalDateTime.ofInstant(Instant.ofEpochSecond(job.createdAt()), ZoneOffset.UTC);
            results.add(new RawExternalListing(
                    SOURCE_NAME,
                    job.slug(),
                    job.title(),
                    job.companyName(),
                    null,
                    "GENERAL",
                    job.description(),
                    job.location(),
                    Boolean.TRUE.equals(job.remote()),
                    job.jobTypes(),
                    null,
                    null,
                    "EUR",
                    null,
                    job.url(),
                    job.url(),
                    publishedAt,
                    null,
                    job.tags()));
        }
        return results;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ArbeitnowResponse(List<ArbeitnowJob> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ArbeitnowJob(
            String slug,
            @JsonProperty("company_name") String companyName,
            String title,
            String description,
            Boolean remote,
            String url,
            List<String> tags,
            @JsonProperty("job_types") List<String> jobTypes,
            String location,
            @JsonProperty("created_at") Long createdAt) {
    }
}
