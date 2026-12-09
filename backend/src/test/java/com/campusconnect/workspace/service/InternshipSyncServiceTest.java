package com.campusconnect.workspace.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import com.campusconnect.workspace.dto.OpportunitySyncSummaryResponse;
import com.campusconnect.workspace.provider.InternshipProvider;
import com.campusconnect.workspace.provider.RawExternalListing;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

class InternshipSyncServiceTest {

        @Test
        @SuppressWarnings("unchecked")
        void filtersIndiaOnlyInternshipsDeduplicatesAndLogsReasons() {
                JdbcTemplate jdbc = mock(JdbcTemplate.class);
                OpportunitySkillsRepository skillsRepo = mock(OpportunitySkillsRepository.class);

                when(jdbc.query(argThat((String sql) -> sql != null && sql.contains("from users")),
                                any(RowMapper.class)))
                                .thenReturn(List.of(1L));
                when(jdbc.query(argThat((String sql) -> sql != null && sql.contains("from opportunities")),
                                any(RowMapper.class)))
                                .thenReturn(List.of());
                when(jdbc.query(
                                eq("select opportunity_id from opportunities where source_name = ? and external_id = ?"),
                                any(RowMapper.class),
                                any(),
                                any())).thenReturn(List.of(101L));
                when(jdbc.update(anyString())).thenReturn(1);

                RawExternalListing validIndia = new RawExternalListing(
                                "ADZUNA", "in-1", "Software Engineering Intern", "Acme India", null,
                                "GENERAL", "Spring Boot internship", "Bengaluru, India", false, List.of("internship"),
                                null, null, "INR", null, "https://acme.in/apply", "https://acme.in/apply",
                                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(15), List.of("Java"));
                RawExternalListing duplicate = new RawExternalListing(
                                "REMOTIVE", "rem-9", "Software Engineering Intern", "Acme India", null,
                                "GENERAL", "Spring Boot internship", "Remote - India", true, List.of("internship"),
                                null, null, "USD", null, "https://acme.in/apply", "https://acme.in/apply",
                                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(15), List.of("Java"));
                RawExternalListing foreignOnly = new RawExternalListing(
                                "ARBEITNOW", "de-1", "Marketing Intern", "Berlin GmbH", null,
                                "GENERAL", "Berlin office", "Berlin, Germany", false, List.of("internship"),
                                null, null, "EUR", null, "https://berlin.de/apply", "https://berlin.de/apply",
                                LocalDateTime.now().minusDays(1), null, List.of());
                RawExternalListing fullTimeJob = new RawExternalListing(
                                "ADZUNA", "in-2", "Senior Java Developer", "Acme India", null,
                                "GENERAL", "Full time", "Pune, India", false, List.of("full_time"),
                                null, null, "INR", null, "https://acme.in/senior", "https://acme.in/senior",
                                LocalDateTime.now().minusDays(1), null, List.of());

                InternshipProvider p1 = mock(InternshipProvider.class);
                when(p1.providerName()).thenReturn("ADZUNA");
                when(p1.isEnabled()).thenReturn(true);
                when(p1.fetchRawListings()).thenReturn(List.of(validIndia, fullTimeJob));

                InternshipProvider p2 = mock(InternshipProvider.class);
                when(p2.providerName()).thenReturn("REMOTIVE");
                when(p2.isEnabled()).thenReturn(true);
                when(p2.fetchRawListings()).thenReturn(List.of(duplicate));

                InternshipProvider p3 = mock(InternshipProvider.class);
                when(p3.providerName()).thenReturn("ARBEITNOW");
                when(p3.isEnabled()).thenReturn(true);
                when(p3.fetchRawListings()).thenReturn(List.of(foreignOnly));

                InternshipSyncService service = new InternshipSyncService(
                                List.of(p1, p2, p3), jdbc, skillsRepo, true);

                OpportunitySyncSummaryResponse summary = service.syncAllProviders();
                assertEquals(4, summary.totalFetched());
                assertEquals(1, summary.accepted());
                assertEquals(3, summary.rejected());
                assertEquals(1, summary.upserted());
                assertEquals(1, summary.deduplicated());
                assertEquals(1, summary.rejectionReasons().get("NOT_INTERNSHIP"));
                assertEquals(1, summary.rejectionReasons().get("NOT_ELIGIBLE_IN_INDIA"));
                assertEquals(1, summary.rejectionReasons().get("DUPLICATE"));
                verify(skillsRepo, times(1)).replaceForOpportunity(eq(101L), anyList());
        }
}
