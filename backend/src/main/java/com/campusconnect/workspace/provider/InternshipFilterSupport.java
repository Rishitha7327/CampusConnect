package com.campusconnect.workspace.provider;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public final class InternshipFilterSupport {

    public enum RejectionReason {
        MISSING_REQUIRED_FIELDS,
        EXPIRED,
        NOT_INTERNSHIP,
        NOT_ELIGIBLE_IN_INDIA,
        DUPLICATE
    }

    public record FilterEvaluation(
            boolean accepted,
            RejectionReason rejectionReason,
            NormalizedInternship normalized) {

        public static FilterEvaluation accept(NormalizedInternship normalized) {
            return new FilterEvaluation(true, null, normalized);
        }

        public static FilterEvaluation reject(RejectionReason reason) {
            return new FilterEvaluation(false, reason, null);
        }
    }

    private static final Pattern INTERN_TITLE_PATTERN = Pattern.compile(
            "\\b(intern|internship|interns|co-op|apprentice|apprenticeship|trainee)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern EXCLUDED_EMPLOYMENT_TITLE_PATTERN = Pattern.compile(
            "\\b(senior|sr\\.|staff|principal|lead|director|vp|vice president|head of|manager|architect|freelance|freelancer|contractor|consultant|full[- ]time|permanent|werkstudent|working student)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern INDIA_LOCATION_PATTERN = Pattern.compile(
            "(\\bindia\\b|,\\s*in\\b|\\b(bengaluru|bangalore|hyderabad|mumbai|pune|chennai|delhi|new delhi|noida|gurugram|gurgaon|kolkata|ahmedabad|jaipur|kochi|chandigarh|indore|coimbatore|thiruvananthapuram|bhubaneswar|nagpur|surat|vadodara|visakhapatnam|lucknow|patna|bhopal|mysuru|mysore|mohali|karnataka|maharashtra|tamil nadu|telangana|andhra pradesh|uttar pradesh|kerala|gujarat|west bengal|rajasthan)\\b)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern INDIA_ELIGIBLE_REMOTE_PATTERN = Pattern.compile(
            "\\b(india|worldwide|global|anywhere|work from anywhere|apac|asia-pacific|asia pacific)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FOREIGN_RESTRICTION_PATTERN = Pattern.compile(
            "(\\b(us only|usa only|u\\.s\\. only|united states only|uk only|u\\.k\\. only|united kingdom only|canada only|europe only|eu only|germany only|australia only|emea only|latam only|americas only|north america only|cet timezone|est only|pst only)\\b|must reside in (the )?(us|usa|uk|united states|canada|europe|eu|germany)|authorized to work in (the )?(us|usa|uk|united states|canada|eu))",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FOREIGN_PLACE_PATTERN = Pattern.compile(
            "\\b(germany|deutschland|munich|berlin|hamburg|frankfurt|stuttgart|cologne|düsseldorf|thüringen|bayern|united states|usa|new york|san francisco|california|texas|seattle|austin|boston|chicago|canada|toronto|vancouver|united kingdom|london|manchester|france|paris|netherlands|amsterdam|spain|madrid|italy|milan|switzerland|zurich|sweden|poland|australia|sydney|melbourne|emea|latam|europe|north america|americas)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    private InternshipFilterSupport() {
    }

    public static RestClient buildRestClient(int connectTimeoutMs, int readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder()
                .requestFactory(factory)
                .defaultHeader("User-Agent", "CampusConnect/2.0 (Academic Internship Aggregator)")
                .build();
    }

    public static <T> T executeWithRetry(Supplier<T> action, int maxAttempts) {
        RuntimeException lastException = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return action.get();
            } catch (RuntimeException exception) {
                lastException = exception;
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(300L * attempt);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw exception;
                    }
                }
            }
        }
        throw lastException;
    }

    public static FilterEvaluation evaluateListing(RawExternalListing raw, LocalDateTime now) {
        if (raw == null) {
            return FilterEvaluation.reject(RejectionReason.MISSING_REQUIRED_FIELDS);
        }
        String url = sanitizeUrl(raw.applyUrl());
        String sourceUrl = sanitizeUrl(raw.sourceUrl());
        String externalId = truncate(raw.externalId(), 255);
        String title = truncate(raw.title(), 200);
        String company = truncate(raw.companyName(), 200);
        if (url == null || externalId == null || title == null || company == null) {
            return FilterEvaluation.reject(RejectionReason.MISSING_REQUIRED_FIELDS);
        }
        if (raw.applicationDeadline() != null && raw.applicationDeadline().isBefore(now)) {
            return FilterEvaluation.reject(RejectionReason.EXPIRED);
        }
        if (!isGenuineInternship(title, raw.jobTypes())) {
            return FilterEvaluation.reject(RejectionReason.NOT_INTERNSHIP);
        }
        String description = stripHtml(raw.description());
        String location = truncate(raw.location(), 200);
        if (!isEligibleInIndia(raw.remoteFlag(), title, location, description)) {
            return FilterEvaluation.reject(RejectionReason.NOT_ELIGIBLE_IN_INDIA);
        }
        String workMode = normalizeWorkMode(raw.remoteFlag(), title, location, description);
        String stipendText = truncate(raw.stipendText(), 160);
        return FilterEvaluation.accept(new NormalizedInternship(
                raw.sourceName(),
                externalId,
                title,
                company,
                sanitizeUrl(raw.companyLogoUrl()),
                truncate(raw.category(), 40) == null ? "GENERAL" : truncate(raw.category(), 40),
                description,
                location,
                workMode,
                "REMOTE".equals(workMode),
                raw.stipendAmount(),
                stipendText,
                raw.currency(),
                detectPaid(stipendText, raw.stipendAmount()),
                raw.durationMonths(),
                sourceUrl != null ? sourceUrl : url,
                url,
                raw.publishedAt(),
                raw.applicationDeadline(),
                normalizeSkills(raw.skills())));
    }

    public static boolean isGenuineInternship(String title, Collection<String> jobTypes) {
        if (title == null || title.isBlank()) {
            return false;
        }
        if (EXCLUDED_EMPLOYMENT_TITLE_PATTERN.matcher(title).find()) {
            return false;
        }
        boolean hasInternTitle = INTERN_TITLE_PATTERN.matcher(title).find();
        boolean hasInternType = jobTypes != null && jobTypes.stream()
                .filter(type -> type != null && !type.isBlank())
                .map(type -> type.toLowerCase(Locale.ROOT))
                .anyMatch(type -> type.contains("intern"));
        boolean hasNonInternTypeOnly = jobTypes != null && !jobTypes.isEmpty() && jobTypes.stream()
                .filter(type -> type != null && !type.isBlank())
                .map(type -> type.toLowerCase(Locale.ROOT))
                .anyMatch(type -> type.contains("full") || type.contains("permanent")
                        || type.contains("freelance") || type.contains("contract"));

        if (hasNonInternTypeOnly && !hasInternTitle) {
            return false;
        }
        return hasInternTitle || hasInternType;
    }

    public static boolean isEligibleInIndia(
            boolean remoteFlag,
            String title,
            String location,
            String description) {
        String locText = location == null ? "" : location;
        String titleText = title == null ? "" : title;
        String descText = description == null ? "" : description;
        String combined = locText + " " + titleText + " " + descText;

        if (FOREIGN_RESTRICTION_PATTERN.matcher(combined).find()) {
            return false;
        }
        if (INDIA_LOCATION_PATTERN.matcher(locText).find()
                || INDIA_LOCATION_PATTERN.matcher(titleText).find()) {
            return true;
        }
        boolean hasForeignLocation = FOREIGN_PLACE_PATTERN.matcher(locText).find()
                || FOREIGN_PLACE_PATTERN.matcher(titleText).find();
        if (hasForeignLocation && !INDIA_ELIGIBLE_REMOTE_PATTERN.matcher(locText).find()) {
            return false;
        }
        boolean appearsRemote = remoteFlag
                || locText.toLowerCase(Locale.ROOT).contains("remote")
                || titleText.toLowerCase(Locale.ROOT).contains("remote");
        if (appearsRemote) {
            return INDIA_ELIGIBLE_REMOTE_PATTERN.matcher(locText).find()
                    || INDIA_ELIGIBLE_REMOTE_PATTERN.matcher(titleText).find();
        }
        return false;
    }

    public static String sanitizeUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String trimmed = rawUrl.trim();
        if (trimmed.length() > 1024) {
            return null;
        }
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                return null;
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                return null;
            }
            return uri.toString();
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public static String stripHtml(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</(p|li|div|h[1-6])>", "\n");
        text = HTML_TAG_PATTERN.matcher(text).replaceAll(" ");
        text = text.replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#39;", "'")
                .replace("&quot;", "\"");
        text = WHITESPACE_PATTERN.matcher(text).replaceAll(" ").trim();
        if (text.isEmpty()) {
            return null;
        }
        return text.length() > 8000 ? text.substring(0, 8000) : text;
    }

    public static String normalizeWorkMode(boolean remote, String title, String location, String description) {
        if (remote) {
            return "REMOTE";
        }
        String combined = ((title == null ? "" : title) + " " + (location == null ? "" : location)
                + " " + (description == null ? "" : description)).toLowerCase(Locale.ROOT);
        if (combined.contains("hybrid")) {
            return "HYBRID";
        }
        if (combined.contains("remote")) {
            return "REMOTE";
        }
        return "ONSITE";
    }

    public static Boolean detectPaid(String stipendText, BigDecimal stipendAmount) {
        if (stipendAmount != null) {
            return stipendAmount.compareTo(BigDecimal.ZERO) > 0;
        }
        if (stipendText == null || stipendText.isBlank()) {
            return null;
        }
        String lower = stipendText.toLowerCase(Locale.ROOT);
        if (lower.contains("unpaid") || lower.contains("volunteer")) {
            return Boolean.FALSE;
        }
        if (lower.matches(".*\\d+.*")) {
            return Boolean.TRUE;
        }
        return null;
    }

    public static List<String> normalizeSkills(List<String> rawSkills) {
        if (rawSkills == null || rawSkills.isEmpty()) {
            return List.of();
        }
        return rawSkills.stream()
                .filter(skill -> skill != null && !skill.isBlank())
                .map(String::trim)
                .map(skill -> skill.length() > 80 ? skill.substring(0, 80) : skill)
                .distinct()
                .limit(20)
                .toList();
    }

    public static String truncate(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }
}
