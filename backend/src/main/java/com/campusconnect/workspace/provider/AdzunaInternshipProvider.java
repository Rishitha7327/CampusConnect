package com.campusconnect.workspace.provider;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AdzunaInternshipProvider implements InternshipProvider {

    public static final String SOURCE_NAME = "ADZUNA";

    private final RestClient restClient;
    private final String appId;
    private final String appKey;
    private final String country;

    public AdzunaInternshipProvider(
            @Value("${campusconnect.internships.adzuna.app-id:}") String appId,
            @Value("${campusconnect.internships.adzuna.app-key:}") String appKey,
            @Value("${campusconnect.internships.adzuna.country:in}") String country) {
        this.appId = appId == null ? "" : appId.trim();
        this.appKey = appKey == null ? "" : appKey.trim();
        this.country = country == null || country.isBlank() ? "in" : country.trim().toLowerCase(Locale.ROOT);
        this.restClient = InternshipFilterSupport.buildRestClient(5000, 12000);
    }

    @Override
    public String providerName() {
        return SOURCE_NAME;
    }

    @Override
    public boolean isEnabled() {
        return !appId.isEmpty() && !appKey.isEmpty();
    }

    @Override
    public List<RawExternalListing> fetchRawListings() {
        if (!isEnabled()) {
            return List.of();
        }
        String uri = String.format(
                "https://api.adzuna.com/v1/api/jobs/%s/search/1?app_id=%s&app_key=%s&what=internship&results_per_page=25&content-type=application/json",
                country, appId, appKey);
        AdzunaResponse response = InternshipFilterSupport.executeWithRetry(
                () -> restClient.get().uri(uri).retrieve().body(AdzunaResponse.class),
                2);
        if (response == null || response.results() == null) {
            return List.of();
        }
        List<RawExternalListing> items = new ArrayList<>();
        for (AdzunaJob job : response.results()) {
            if (job == null) {
                continue;
            }
            BigDecimal salary = job.salaryMin() != null ? job.salaryMin() : job.salaryMax();
            String currency = "in".equals(country) ? "INR" : "USD";
            String category = job.category() == null || job.category().tag() == null
                    ? "GENERAL"
                    : job.category().tag().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
            items.add(new RawExternalListing(
                    SOURCE_NAME,
                    job.id(),
                    job.title(),
                    job.company() == null ? null : job.company().displayName(),
                    null,
                    category,
                    job.description(),
                    job.location() == null ? null : job.location().displayName(),
                    false,
                    job.contractType() == null ? List.of() : List.of(job.contractType()),
                    salary,
                    null,
                    currency,
                    null,
                    job.redirectUrl(),
                    job.redirectUrl(),
                    parseInstant(job.created()),
                    null,
                    List.of()));
        }
        return items;
    }

    private LocalDateTime parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.ofInstant(Instant.parse(value.trim()), ZoneOffset.UTC);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdzunaResponse(List<AdzunaJob> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdzunaJob(
            String id,
            String title,
            String description,
            @JsonProperty("redirect_url") String redirectUrl,
            @JsonProperty("contract_type") String contractType,
            @JsonProperty("salary_min") BigDecimal salaryMin,
            @JsonProperty("salary_max") BigDecimal salaryMax,
            String created,
            AdzunaCompany company,
            AdzunaLocation location,
            AdzunaCategory category) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdzunaCompany(@JsonProperty("display_name") String displayName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdzunaLocation(@JsonProperty("display_name") String displayName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AdzunaCategory(String tag) {
    }
}
