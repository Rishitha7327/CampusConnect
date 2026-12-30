package com.campusconnect.assistant.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.campusconnect.assistant.dto.AssistantChatRequest;
import com.campusconnect.assistant.dto.AssistantChatResponse;
import com.campusconnect.assistant.dto.AssistantSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CampusAssistantService {

    private final JdbcTemplate jdbc;
    private final GeminiClient geminiClient;

    public CampusAssistantService(JdbcTemplate jdbc) {
        this(jdbc, new GeminiClient("", "gemini-2.0-flash"));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CampusAssistantService(JdbcTemplate jdbc, GeminiClient geminiClient) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.geminiClient = Objects.requireNonNull(geminiClient, "geminiClient must not be null");
    }

    @Transactional(readOnly = true)
    public AssistantChatResponse answer(Long userId, String role, AssistantChatRequest request) {
        String question = request.question().trim();
        String lower = question.toLowerCase(Locale.ROOT);
        String language = request.resolvedLanguage();
        String safeRole = role == null ? "STUDENT" : role.toUpperCase(Locale.ROOT);

        List<AssistantSource> sources = new ArrayList<>();
        if (mentionsTasksOrToday(lower)) {
            sources.addAll(findPersonalTaskSources(userId, safeRole));
        }
        if (mentionsFaculty(lower)) {
            sources.addAll(findFacultySources(lower, safeRole));
        }
        if (mentionsMeetings(lower)) {
            sources.add(meetingProcedureSource(safeRole));
        }
        if (mentionsAnnouncements(lower)) {
            sources.addAll(findAnnouncementSources(safeRole));
        }
        if (mentionsOpportunities(lower)) {
            sources.addAll(findOpportunitySources(safeRole));
        }
        if (mentionsAcademics(lower)) {
            sources.add(academicProceduresSource(safeRole));
        }

        if (geminiClient.isConfigured()) {
            String context = buildRagContext(userId, safeRole, sources);
            String languageInstruction = "te".equals(language)
                    ? "Respond primarily in natural Telugu (తెలుగు) unless the user clearly writes in another language."
                    : "Match the user's language naturally (English, Telugu, or Tenglish/Romanized Telugu if they use it).";
            String systemPrompt = "You are CampusConnect AI, a helpful, friendly, ChatGPT-like university assistant. "
                    + "The user's role is " + safeRole + ". "
                    + languageInstruction + " "
                    + "If the question is casual/conversational (like greetings or 'tinnvaa?'), respond warmly and naturally like a friend. "
                    + "If the question is about CampusConnect, faculty, meetings, announcements, or internships, answer accurately using the provided live campus context.\n\n"
                    + "LIVE CAMPUS CONTEXT:\n" + context;
            String aiReply = geminiClient.generate(systemPrompt, question);
            if (aiReply != null && !aiReply.isBlank()) {
                return new AssistantChatResponse(aiReply.trim(), language, "gemini", sources);
            }
        }

        if (isGreeting(lower)) {
            return new AssistantChatResponse(greetingAnswer(language, safeRole), language, "grounded", List.of());
        }
        if (mentionsTasksOrToday(lower)) {
            List<AssistantSource> taskSources = sources.isEmpty()
                    ? findPersonalTaskSources(userId, safeRole)
                    : sources;
            return new AssistantChatResponse(
                    buildPersonalTasksAnswer(language, safeRole, taskSources), language, "grounded", taskSources);
        }
        if (sources.isEmpty()) {
            sources.add(academicProceduresSource(safeRole));
            sources.add(meetingProcedureSource(safeRole));
            if ("STUDENT".equals(safeRole)) {
                sources.addAll(findFacultySources("", safeRole));
            }
        }

        String answer = buildGroundedAnswer(language, safeRole, sources);
        return new AssistantChatResponse(answer, language, "grounded", sources);
    }

    private String buildRagContext(Long userId, String role, List<AssistantSource> sources) {
        StringBuilder sb = new StringBuilder();
        for (AssistantSource s : sources) {
            sb.append("- ").append(s.title()).append(" (").append(s.category()).append("): ")
                    .append(s.snippet()).append("\n");
        }
        if (sb.isEmpty()) {
            for (AssistantSource s : findPersonalTaskSources(userId, role)) {
                sb.append("- ").append(s.title()).append(" (").append(s.category()).append("): ")
                        .append(s.snippet()).append("\n");
            }
        }
        return sb.toString();
    }

    private List<AssistantSource> findFacultySources(String lower, String role) {
        String path = "STUDENT".equals(role) ? "/student/faculty" : "/admin/faculty";
        List<AssistantSource> rows = jdbc.query("""
                select u.name, coalesce(fp.designation, 'Faculty') as designation,
                       coalesce(d.name, 'General') as department,
                       coalesce(fp.visiting_hours_note, 'See cabin locations') as cabin
                from faculty_profiles fp
                join users u on u.user_id = fp.user_id
                left join departments d on d.department_id = fp.department_id
                where fp.is_active = 1 and fp.is_listed_in_directory = 1
                order by u.name
                limit 10
                """, (rs, row) -> new AssistantSource(
                rs.getString("name"),
                "Faculty Directory",
                rs.getString("designation") + " · " + rs.getString("department")
                        + " · Cabin: " + rs.getString("cabin"),
                "FACULTY".equals(role) ? "/faculty/profile" : path));
        if (lower.isBlank()) {
            return rows.stream().limit(3).toList();
        }
        List<AssistantSource> filtered = rows.stream()
                .filter(s -> s.title().toLowerCase(Locale.ROOT).contains(lower)
                        || lower.contains(s.title().toLowerCase(Locale.ROOT))
                        || s.snippet().toLowerCase(Locale.ROOT).contains("cabin"))
                .toList();
        return filtered.isEmpty() ? rows.stream().limit(3).toList() : filtered;
    }

    private List<AssistantSource> findAnnouncementSources(String role) {
        String path = "ADMIN".equals(role) ? "/admin/announcements"
                : "FACULTY".equals(role) ? "/faculty/announcements"
                        : "/student/announcements";
        return jdbc.query("""
                select a.title, coalesce(left(a.body, 140), '') as snippet
                from announcements a
                join announcement_statuses ast on ast.announcement_status_id = a.announcement_status_id
                where ast.code = 'PUBLISHED'
                order by a.created_at desc
                limit 3
                """, (rs, row) -> new AssistantSource(
                rs.getString("title"),
                "Announcements",
                rs.getString("snippet"),
                path));
    }

    private List<AssistantSource> findOpportunitySources(String role) {
        String path = "STUDENT".equals(role) ? "/student/opportunities" : "/" + role.toLowerCase(Locale.ROOT) + "/opportunities";
        return jdbc.query("""
                select title, coalesce(company_name, 'Campus') as company
                from opportunities
                where is_active = 1
                order by created_at desc
                limit 3
                """, (rs, row) -> new AssistantSource(
                rs.getString("title"),
                "Opportunities",
                "Posted by " + rs.getString("company"),
                path));
    }

    private AssistantSource meetingProcedureSource(String role) {
        String path = "FACULTY".equals(role) ? "/faculty/meetings"
                : "STUDENT".equals(role) ? "/student/communication" : "/admin/dashboard";
        return new AssistantSource(
                "Faculty Appointment & Meeting Procedure",
                "Academic Procedure",
                "Students can request published faculty slots, reschedule pending or accepted meetings "
                        + "to another open slot, and cancel with an optional reason. Faculty can accept, "
                        + "reject, reschedule, or cancel accepted meetings with automated reminders.",
                path);
    }

    private AssistantSource academicProceduresSource(String role) {
        String path = "STUDENT".equals(role) ? "/student/dashboard"
                : "FACULTY".equals(role) ? "/faculty/dashboard" : "/admin/dashboard";
        return new AssistantSource(
                "Campus Academic & Portal Guide",
                "University Document",
                "Use CampusConnect to manage faculty appointments, check announcements, browse the "
                        + "faculty directory and cabin locations, and track internship applications.",
                path);
    }

    private String buildGroundedAnswer(String language, String role, List<AssistantSource> sources) {
        boolean telugu = "te".equals(language);
        StringBuilder sb = new StringBuilder();
        if (telugu) {
            sb.append("మీ ప్రశ్నకు సంబంధించిన క్యాంపస్ సమాచారం (")
                    .append(role)
                    .append(" అనుమతుల ప్రకారం):\n");
        } else {
            sb.append("Here is what I found in CampusConnect (scoped to your ")
                    .append(role)
                    .append(" permissions):\n");
        }
        for (int i = 0; i < sources.size(); i++) {
            AssistantSource source = sources.get(i);
            sb.append("\n")
                    .append(i + 1)
                    .append(". ")
                    .append(source.title())
                    .append(" (")
                    .append(source.category())
                    .append("): ")
                    .append(source.snippet());
        }
        if (telugu) {
            sb.append("\n\nపూర్తి వివరాల కోసం క్రింది సోర్స్ లింక్‌లను తెరవండి.");
        } else {
            sb.append("\n\nOpen any cited source below to view full details.");
        }
        return sb.toString();
    }

    private boolean isGreeting(String lower) {
        return lower.matches("^(hi+|hello+|heelo+|hey+|hlo+|good\\s+(morning|afternoon|evening)|namaste|నమస్కారం|హలో|హాయ్)[!.?\\s]*$")
                || lower.contains("how are you")
                || lower.contains("how are u")
                || lower.contains("who are you")
                || lower.equals("thanks")
                || lower.equals("thank you");
    }

    private String greetingAnswer(String language, String role) {
        if ("te".equals(language)) {
            return "నమస్కారం! నేను బాగున్నాను 😊. మీ " + role
                    + " ఖాతాకు సంబంధించిన ఫ్యాకల్టీ వివరాలు, ఈరోజు మీటింగ్‌లు/పనులు, ప్రకటనలు, లేదా ఇంటర్న్‌షిప్‌ల గురించి అడగండి.";
        }
        return "Hey! I'm doing great 😊 I'm your CampusConnect AI Assistant.\n"
                + "You can ask me things like:\n"
                + "• \"What are my tasks today?\"\n"
                + "• \"Find faculty cabin locations\"\n"
                + "• \"Show latest campus announcements\"\n"
                + "• \"How do I reschedule or cancel a meeting?\"";
    }

    private boolean mentionsTasksOrToday(String lower) {
        return lower.contains("task") || lower.contains("today") || lower.contains("to do")
                || lower.contains("todo") || (lower.contains("schedule") && !lower.contains("reschedule"))
                || lower.contains("agenda") || lower.contains("my day") || lower.contains("upcoming")
                || lower.contains("ఈరోజు") || lower.contains("పనులు");
    }

    private List<AssistantSource> findPersonalTaskSources(Long userId, String role) {
        List<AssistantSource> sources = new ArrayList<>();
        String meetingsPath = "FACULTY".equals(role) ? "/faculty/meetings" : "/student/communication";
        if ("STUDENT".equals(role) || "FACULTY".equals(role)) {
            String column = "FACULTY".equals(role) ? "mr.faculty_id" : "mr.student_id";
            List<AssistantSource> upcomingMeetings = jdbc.query("""
                    select mr.purpose, ms.code as status, s.slot_date, s.start_time, s.end_time
                    from meeting_requests mr
                    join meeting_statuses ms on ms.meeting_status_id = mr.meeting_status_id
                    join faculty_availability_slots s on s.slot_id = mr.slot_id
                    where %s = ? and ms.code in ('PENDING', 'APPROVED')
                    order by s.slot_date, s.start_time
                    limit 5
                    """.formatted(column), (rs, row) -> new AssistantSource(
                    rs.getString("purpose"),
                    rs.getString("status"),
                    rs.getDate("slot_date") + " · " + rs.getTime("start_time").toLocalTime()
                            + "–" + rs.getTime("end_time").toLocalTime(),
                    meetingsPath), userId);
            sources.addAll(upcomingMeetings);
        }
        if ("STUDENT".equals(role)) {
            Integer openOpps = jdbc.queryForObject(
                    "select count(*) from opportunities where is_active = 1", Integer.class);
            if (openOpps != null && openOpps > 0) {
                sources.add(new AssistantSource(
                        "Open Internships & Opportunities",
                        "Opportunities",
                        openOpps + " active opportunities available to review or apply.",
                        "/student/opportunities"));
            }
        }
        return sources;
    }

    private String buildPersonalTasksAnswer(String language, String role, List<AssistantSource> sources) {
        boolean telugu = "te".equals(language);
        if (sources.isEmpty()) {
            return telugu
                    ? "ప్రస్తుతం మీ " + role + " ఖాతాకు పెండింగ్ పనులు లేదా రాబోయే మీటింగ్‌లు లేవు."
                    : "You're all caught up! There are no pending or upcoming meetings on your "
                            + role + " account right now.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(telugu
                ? "మీ రాబోయే పనులు మరియు మీటింగ్‌లు:\n"
                : "Here are your upcoming meetings & tasks:\n");
        for (int i = 0; i < sources.size(); i++) {
            AssistantSource s = sources.get(i);
            sb.append("\n").append(i + 1).append(". [").append(s.category()).append("] ")
                    .append(s.title()).append(" — ").append(s.snippet());
        }
        return sb.toString();
    }

    private boolean mentionsFaculty(String lower) {
        return lower.contains("faculty") || lower.contains("professor") || lower.contains("prof")
                || lower.contains("dr") || lower.contains("cabin") || lower.contains("rao")
                || lower.contains("department") || lower.contains("ఫ్యాకల్టీ") || lower.contains("క్యాబిన్");
    }

    private boolean mentionsMeetings(String lower) {
        return lower.contains("meeting") || lower.contains("appointment") || lower.contains("slot")
                || lower.contains("reschedule") || lower.contains("cancel") || lower.contains("మీటింగ్");
    }

    private boolean mentionsAnnouncements(String lower) {
        return lower.contains("announcement") || lower.contains("notice") || lower.contains("circular")
                || lower.contains("ప్రకటన");
    }

    private boolean mentionsOpportunities(String lower) {
        return lower.contains("internship") || lower.contains("job") || lower.contains("placement")
                || lower.contains("opportunity") || lower.contains("ఉద్యోగ") || lower.contains("ఇంటర్న్");
    }

    private boolean mentionsAcademics(String lower) {
        return lower.contains("rule") || lower.contains("procedure") || lower.contains("exam")
                || lower.contains("attendance") || lower.contains("academic") || lower.contains("help")
                || lower.contains("నియమ") || lower.contains("పరీక్ష");
    }
}
