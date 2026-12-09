package com.campusconnect.workspace.provider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.campusconnect.workspace.provider.InternshipFilterSupport.FilterEvaluation;
import com.campusconnect.workspace.provider.InternshipFilterSupport.RejectionReason;
import org.junit.jupiter.api.Test;

class InternshipFilterSupportTest {

    @Test
    void acceptsIndianLocationsAndEligibleRemoteListings() {
        assertTrue(InternshipFilterSupport.isEligibleInIndia(false, "Software Intern", "Bengaluru, Karnataka", null));
        assertTrue(InternshipFilterSupport.isEligibleInIndia(false, "Data Science Intern", "Hyderabad, India", null));
        assertTrue(InternshipFilterSupport.isEligibleInIndia(true, "Backend Intern", "Remote - India", null));
        assertTrue(InternshipFilterSupport.isEligibleInIndia(true, "Product Intern", "Worldwide", null));
        assertTrue(InternshipFilterSupport.isEligibleInIndia(true, "AI Intern", "Remote (APAC)", null));
    }

    @Test
    void rejectsForeignOnlyAndUnverifiedRemoteListings() {
        assertFalse(InternshipFilterSupport.isEligibleInIndia(false, "Launch Intern", "Berlin, Germany", null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(false, "Marketing Intern", "Munich, Bayern, Germany", null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(false, "Software Intern", "San Francisco, USA", null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(true, "Remote Intern", "Remote", null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(true, "Remote Intern", null, null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(true, "Remote Intern", "US only", null));
        assertFalse(InternshipFilterSupport.isEligibleInIndia(
                true, "Remote Intern", "Worldwide", "Applicants must reside in the US."));
    }

    @Test
    void acceptsGenuineInternshipsAndRejectsFullTimePermanentFreelanceRoles() {
        assertTrue(InternshipFilterSupport.isGenuineInternship(
                "Software Engineering Intern", List.of("full_time")));
        assertTrue(InternshipFilterSupport.isGenuineInternship(
                "Graduate Internship Program - Cloud", List.of()));
        assertTrue(InternshipFilterSupport.isGenuineInternship(
                "Backend Developer", List.of("Internship")));

        assertFalse(InternshipFilterSupport.isGenuineInternship(
                "Senior Software Engineer", List.of("full_time")));
        assertFalse(InternshipFilterSupport.isGenuineInternship(
                "Freelance React Developer", List.of("freelance")));
        assertFalse(InternshipFilterSupport.isGenuineInternship(
                "Permanent Java Developer", List.of("permanent")));
        assertFalse(InternshipFilterSupport.isGenuineInternship(
                "Werkstudent Software Engineering", List.of("Working Student")));
    }

    @Test
    void rejectsExpiredListingsInEvaluate() {
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 12, 0);
        RawExternalListing expired = new RawExternalListing(
                "ADZUNA", "exp-1", "Java Intern", "Tech India", null, "GENERAL",
                "Build APIs", "Pune, India", false, List.of("internship"),
                null, null, "INR", null, "https://example.in/1", "https://example.in/1",
                now.minusDays(10), now.minusDays(1), List.of("Java"));

        FilterEvaluation result = InternshipFilterSupport.evaluateListing(expired, now);
        assertFalse(result.accepted());
        assertEquals(RejectionReason.EXPIRED, result.rejectionReason());
    }

    @Test
    void sanitizesUrlsStripsHtmlAndDetectsPaid() {
        assertEquals("https://example.com/jobs/1",
                InternshipFilterSupport.sanitizeUrl("  https://example.com/jobs/1  "));
        assertNull(InternshipFilterSupport.sanitizeUrl("javascript:alert(1)"));
        assertEquals("Build APIs Learn Spring Boot",
                InternshipFilterSupport.stripHtml("<p>Build <strong>APIs</strong></p><li>Learn Spring Boot</li>"));
        assertEquals(Boolean.TRUE, InternshipFilterSupport.detectPaid("INR 20,000/month", null));
        assertEquals(Boolean.FALSE, InternshipFilterSupport.detectPaid("Unpaid internship", null));
        assertEquals(Boolean.TRUE, InternshipFilterSupport.detectPaid(null, new BigDecimal("15000.00")));
        assertNull(InternshipFilterSupport.detectPaid(null, null));
    }
}
