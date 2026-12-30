package com.campusconnect.placement.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.campusconnect.assistant.service.GeminiClient;
import com.campusconnect.placement.dto.OpportunityMatch;
import com.campusconnect.placement.dto.PlacementAnalyzeRequest;
import com.campusconnect.placement.dto.PlacementAnalyzeResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlacementService {

    private static final List<String> KNOWN_SKILLS = List.of(
            "java", "spring", "spring boot", "python", "javascript", "typescript", "react",
            "node", "sql", "mysql", "postgresql", "mongodb", "docker", "kubernetes", "aws",
            "git", "html", "css", "rest", "api", "machine learning", "data science",
            "c++", "c", "dsa", "algorithms", "excel", "power bi", "tableau", "communication",
            "testing", "junit", "linux", "android", "flutter", "firebase");

    private static final Pattern CGPA_PATTERN =
            Pattern.compile("(?i)(?:cgpa|gpa)[^0-9]{0,12}(\\d(?:\\.\\d{1,2})?)");

    private final JdbcTemplate jdbc;
    private final GeminiClient geminiClient;

    public PlacementService(JdbcTemplate jdbc, GeminiClient geminiClient) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.geminiClient = Objects.requireNonNull(geminiClient, "geminiClient must not be null");
    }

    @Transactional(readOnly = true)
    public PlacementAnalyzeResponse analyze(Long studentId, PlacementAnalyzeRequest request) {
        Set<String> studentSkills = extractSkills(request.skills(), request.resumeText());
        Double cgpa = request.cgpa();

        List<OpportunityRow> rows = jdbc.query("""
                select opportunity_id, title, coalesce(company_name, 'Campus') as company_name,
                       coalesce(location, 'Flexible') as location,
                       coalesce(work_mode, 'HYBRID') as work_mode,
                       coalesce(description, '') as description,
                       coalesce(eligibility_criteria, '') as eligibility_criteria
                from opportunities
                where is_active = 1
                order by created_at desc
                limit 50
                """, (rs, rowNum) -> new OpportunityRow(
                rs.getLong("opportunity_id"),
                rs.getString("title"),
                rs.getString("company_name"),
                rs.getString("location"),
                rs.getString("work_mode"),
                rs.getString("description"),
                rs.getString("eligibility_criteria")));

        List<OpportunityMatch> matches = rows.stream()
                .map(row -> scoreOpportunity(row, studentSkills, cgpa))
                .sorted(Comparator.comparingInt(OpportunityMatch::matchScore).reversed())
                .limit(12)
                .toList();

        String feedback = null;
        String mode = "rule-based";
        if (geminiClient.isConfigured()) {
            String summary = buildPromptSummary(studentSkills, cgpa, matches);
            boolean hasFile = request.fileBase64() != null && !request.fileBase64().isBlank()
                    && request.fileMimeType() != null && !request.fileMimeType().isBlank();
            String systemPrompt = "You are a sharp, encouraging university career advisor. "
                    + (hasFile
                            ? "Read the attached resume file carefully (skills, projects, internships, certifications, CGPA). "
                            : "")
                    + "Respond with 4 concise labeled lines (no markdown asterisks):\n"
                    + "Resume Summary: ...\n"
                    + "Strengths: ...\n"
                    + "Skill Gaps to Close: ...\n"
                    + "Next Best Action: ...";
            String userPrompt = hasFile
                    ? "Analyze this attached resume (" + request.fileName() + ") and match it against these campus opportunities:\n\n" + summary
                    : summary;
            feedback = hasFile
                    ? geminiClient.generateWithFile(systemPrompt, userPrompt, request.fileBase64(), request.fileMimeType())
                    : geminiClient.generate(systemPrompt, userPrompt);
            if (feedback != null && !feedback.isBlank()) {
                mode = "gemini";
                feedback = feedback.trim();
            }
        }
        if (feedback == null || feedback.isBlank()) {
            feedback = buildFallbackFeedback(studentSkills, cgpa, matches);
        }

        return new PlacementAnalyzeResponse(
                List.copyOf(studentSkills),
                feedback,
                mode,
                matches);
    }

    private OpportunityMatch scoreOpportunity(
            OpportunityRow row, Set<String> studentSkills, Double cgpa) {
        String combined = (row.title() + " " + row.description() + " " + row.eligibilityCriteria())
                .toLowerCase(Locale.ROOT);
        Set<String> requiredSkills = new LinkedHashSet<>();
        for (String skill : KNOWN_SKILLS) {
            if (containsWord(combined, skill)) {
                requiredSkills.add(skill);
            }
        }

        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String req : requiredSkills) {
            if (studentSkills.contains(req)) {
                matched.add(req);
            } else {
                missing.add(req);
            }
        }

        int score;
        if (requiredSkills.isEmpty()) {
            score = studentSkills.isEmpty() ? 45 : 65;
        } else {
            score = (int) Math.round((matched.size() * 100.0) / requiredSkills.size());
        }

        String eligibility = checkEligibility(row.eligibilityCriteria(), cgpa, score);
        return new OpportunityMatch(
                row.opportunityId(),
                row.title(),
                row.companyName(),
                row.location(),
                row.workMode(),
                score,
                eligibility,
                matched,
                missing);
    }

    private String checkEligibility(String criteria, Double cgpa, int score) {
        if (criteria != null && !criteria.isBlank() && cgpa != null) {
            Matcher matcher = CGPA_PATTERN.matcher(criteria);
            if (matcher.find()) {
                try {
                    double required = Double.parseDouble(matcher.group(1));
                    if (cgpa < required) {
                        return "NOT_ELIGIBLE";
                    }
                } catch (NumberFormatException ignored) {
                    // fall through to score-based check
                }
            }
        }
        if (score >= 50) {
            return "ELIGIBLE";
        }
        return "CHECK_CRITERIA";
    }

    private Set<String> extractSkills(String explicitSkills, String resumeText) {
        Set<String> detected = new LinkedHashSet<>();
        if (explicitSkills != null && !explicitSkills.isBlank()) {
            Arrays.stream(explicitSkills.split(","))
                    .map(s -> s.trim().toLowerCase(Locale.ROOT))
                    .filter(s -> !s.isBlank())
                    .forEach(detected::add);
        }
        if (resumeText != null && !resumeText.isBlank()) {
            String lower = resumeText.toLowerCase(Locale.ROOT);
            for (String skill : KNOWN_SKILLS) {
                if (containsWord(lower, skill)) {
                    detected.add(skill);
                }
            }
        }
        return detected;
    }

    private boolean containsWord(String text, String skill) {
        if (skill.length() <= 2) {
            return Pattern.compile("(?<![a-z0-9])" + Pattern.quote(skill) + "(?![a-z0-9])")
                    .matcher(text).find();
        }
        return text.contains(skill);
    }

    private String buildPromptSummary(
            Set<String> skills, Double cgpa, List<OpportunityMatch> matches) {
        StringBuilder sb = new StringBuilder();
        sb.append("Student CGPA: ").append(cgpa == null ? "Not provided" : cgpa).append("\n");
        sb.append("Detected skills: ").append(skills.isEmpty() ? "None" : String.join(", ", skills)).append("\n");
        sb.append("Top matched opportunities:\n");
        matches.stream().limit(5).forEach(m -> sb.append("- ")
                .append(m.title()).append(" at ").append(m.companyName())
                .append(" (match=").append(m.matchScore()).append("%, status=")
                .append(m.eligibilityStatus()).append(", missing=")
                .append(String.join(", ", m.missingSkills())).append(")\n"));
        return sb.toString();
    }

    private String buildFallbackFeedback(
            Set<String> skills, Double cgpa, List<OpportunityMatch> matches) {
        StringBuilder sb = new StringBuilder();
        sb.append("• Detected ").append(skills.size()).append(" skill(s)");
        if (cgpa != null) {
            sb.append(" and CGPA ").append(cgpa);
        }
        sb.append(".\n");
        if (matches.isEmpty()) {
            sb.append("• No active opportunities found yet. Check back soon!\n");
        } else {
            OpportunityMatch top = matches.getFirst();
            sb.append("• Best match: ").append(top.title()).append(" at ")
                    .append(top.companyName()).append(" (").append(top.matchScore()).append("%).\n");
            if (!top.missingSkills().isEmpty()) {
                sb.append("• Consider strengthening: ")
                        .append(String.join(", ", top.missingSkills())).append(".");
            }
        }
        return sb.toString();
    }

    private record OpportunityRow(
            Long opportunityId,
            String title,
            String companyName,
            String location,
            String workMode,
            String description,
            String eligibilityCriteria) {
    }
}
