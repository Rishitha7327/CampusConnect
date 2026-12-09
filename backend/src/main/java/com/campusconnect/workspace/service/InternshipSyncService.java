package com.campusconnect.workspace.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.campusconnect.workspace.dto.OpportunitySyncSummaryResponse;
import com.campusconnect.workspace.provider.InternshipFilterSupport;
import com.campusconnect.workspace.provider.InternshipFilterSupport.FilterEvaluation;
import com.campusconnect.workspace.provider.InternshipFilterSupport.RejectionReason;
import com.campusconnect.workspace.provider.InternshipProvider;
import com.campusconnect.workspace.provider.NormalizedInternship;
import com.campusconnect.workspace.provider.RawExternalListing;
import com.campusconnect.workspace.repository.OpportunitySkillsRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InternshipSyncService {

    private static final Logger log = LoggerFactory.getLogger(InternshipSyncService.class);

    private final List<InternshipProvider> providers;
    private final JdbcTemplate jdbc;
    private final OpportunitySkillsRepository skillsRepository;
    private final boolean syncEnabled;

    public InternshipSyncService(
            List<InternshipProvider> providers,
            JdbcTemplate jdbc,
            OpportunitySkillsRepository skillsRepository,
            @Value("${campusconnect.internships.sync-enabled:true}") boolean syncEnabled) {
        this.providers = Objects.requireNonNull(providers, "providers must not be null");
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.skillsRepository = Objects.requireNonNull(
                skillsRepository, "skillsRepository must not be null");
        this.syncEnabled = syncEnabled;
    }

    @Scheduled(
            fixedDelayString = "${campusconnect.internships.sync-interval-ms:21600000}",
            initialDelayString = "${campusconnect.internships.initial-delay-ms:15000}")
    public void scheduledSync() {
        if (!syncEnabled) {
            return;
        }
        try {
            OpportunitySyncSummaryResponse summary = syncAllProviders();
            log.info("Scheduled India internship sync completed: fetched={}, accepted={}, rejected={}, upserted={}, deduplicated={}, expiredMarked={}, ineligibleDeactivated={}, rejectionReasons={}",
                    summary.totalFetched(), summary.accepted(), summary.rejected(), summary.upserted(),
                    summary.deduplicated(), summary.expiredMarked(), summary.ineligibleDeactivated(),
                    summary.rejectionReasons());
        } catch (RuntimeException exception) {
            log.warn("Scheduled internship sync failed: {}", exception.getMessage());
        }
    }

    @Transactional
    public OpportunitySyncSummaryResponse syncAllProviders() {
        LocalDateTime now = LocalDateTime.now();
        Long systemActorId = resolveSystemAdminUserId();
        Map<String, Integer> fetchedByProvider = new LinkedHashMap<>();
        Map<String, Integer> acceptedByProvider = new LinkedHashMap<>();
        Map<String, Integer> rejectionReasons = new LinkedHashMap<>();
        Map<String, String> errorsByProvider = new LinkedHashMap<>();
        Set<String> seenProviderIds = new HashSet<>();
        Set<String> seenFingerprints = new HashSet<>();

        int totalFetched = 0;
        int accepted = 0;
        int rejected = 0;
        int upserted = 0;
        int deduplicated = 0;

        for (InternshipProvider provider : providers) {
            if (!provider.isEnabled()) {
                continue;
            }
            try {
                List<RawExternalListing> rawListings = provider.fetchRawListings();
                fetchedByProvider.put(provider.providerName(), rawListings.size());
                totalFetched += rawListings.size();

                int providerAccepted = 0;
                int providerRejected = 0;
                for (RawExternalListing raw : rawListings) {
                    FilterEvaluation evaluation = InternshipFilterSupport.evaluateListing(raw, now);
                    if (!evaluation.accepted()) {
                        rejected++;
                        providerRejected++;
                        String reasonKey = evaluation.rejectionReason().name();
                        rejectionReasons.merge(reasonKey, 1, Integer::sum);
                        continue;
                    }
                    NormalizedInternship item = evaluation.normalized();
                    String providerKey = item.sourceName() + "|" + item.externalId();
                    String fingerprint = fingerprint(item);
                    if (!seenProviderIds.add(providerKey) || !seenFingerprints.add(fingerprint)) {
                        deduplicated++;
                        rejected++;
                        providerRejected++;
                        rejectionReasons.merge(RejectionReason.DUPLICATE.name(), 1, Integer::sum);
                        continue;
                    }
                    accepted++;
                    providerAccepted++;
                    if (systemActorId != null) {
                        Long opportunityId = upsertListing(systemActorId, item, now);
                        if (opportunityId != null) {
                            skillsRepository.replaceForOpportunity(opportunityId, item.skills());
                            upserted++;
                        }
                    }
                }
                acceptedByProvider.put(provider.providerName(), providerAccepted);
                log.info("Provider {} sync: fetched={}, accepted={}, rejected={}",
                        provider.providerName(), rawListings.size(), providerAccepted, providerRejected);
            } catch (RuntimeException exception) {
                log.warn("Internship provider {} failed: {}", provider.providerName(), exception.getMessage());
                errorsByProvider.put(provider.providerName(), "Provider fetch failed");
            }
        }

        int expiredMarked = deactivateExpiredOpportunities();
        int ineligibleDeactivated = deactivateNonIndiaExternalOpportunities();
        log.info("Internship sync summary: fetched={}, accepted={}, rejected={}, updated={}, expiredMarked={}, ineligibleDeactivated={}, reasons={}",
                totalFetched, accepted, rejected, upserted, expiredMarked, ineligibleDeactivated, rejectionReasons);

        return new OpportunitySyncSummaryResponse(
                now,
                totalFetched,
                accepted,
                rejected,
                upserted,
                deduplicated,
                expiredMarked,
                ineligibleDeactivated,
                Map.copyOf(fetchedByProvider),
                Map.copyOf(acceptedByProvider),
                Map.copyOf(rejectionReasons),
                Map.copyOf(errorsByProvider));
    }

    private Long upsertListing(Long actorId, NormalizedInternship item, LocalDateTime verifiedAt) {
        jdbc.update("""
                insert into opportunities (
                    posted_by_user_id, opportunity_type_id, category, department_id,
                    title, company_name, company_logo_url, description,
                    location, work_mode, is_remote, stipend_amount, stipend_text,
                    currency, is_paid, duration_months, source_name, external_id,
                    source_url, apply_url, published_at, last_verified_at,
                    application_deadline, is_verified, admin_confirmed, is_active
                ) values (
                    ?, (select opportunity_type_id from opportunity_types where code = 'INTERNSHIP' and is_active = 1),
                    ?, null, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, 1, 1
                )
                on duplicate key update
                    title = values(title),
                    company_name = values(company_name),
                    company_logo_url = values(company_logo_url),
                    category = values(category),
                    description = values(description),
                    location = values(location),
                    work_mode = values(work_mode),
                    is_remote = values(is_remote),
                    stipend_amount = values(stipend_amount),
                    stipend_text = values(stipend_text),
                    currency = values(currency),
                    is_paid = values(is_paid),
                    source_url = values(source_url),
                    apply_url = values(apply_url),
                    published_at = values(published_at),
                    last_verified_at = values(last_verified_at),
                    application_deadline = values(application_deadline),
                    is_verified = 1,
                    is_active = case
                        when values(application_deadline) is not null and values(application_deadline) < current_timestamp
                        then 0 else 1 end
                """,
                actorId,
                item.category(),
                item.title(),
                item.companyName(),
                item.companyLogoUrl(),
                item.description(),
                item.location(),
                item.workMode(),
                item.remote() ? 1 : 0,
                item.stipendAmount(),
                item.stipendText(),
                item.currency() == null ? "INR" : item.currency(),
                item.paid() == null ? null : (item.paid() ? 1 : 0),
                item.durationMonths(),
                item.sourceName(),
                item.externalId(),
                item.sourceUrl(),
                item.applyUrl(),
                item.publishedAt(),
                verifiedAt,
                item.applicationDeadline());

        List<Long> ids = jdbc.query(
                "select opportunity_id from opportunities where source_name = ? and external_id = ?",
                (rs, row) -> rs.getLong(1),
                item.sourceName(),
                item.externalId());
        return ids.isEmpty() ? null : ids.getFirst();
    }

    private int deactivateExpiredOpportunities() {
        return jdbc.update("""
                update opportunities
                set is_active = 0
                where is_active = 1
                  and (
                      (application_deadline is not null and application_deadline < current_timestamp)
                      or (source_name not in ('CAMPUS_ADMIN', 'CAMPUS_FACULTY')
                          and last_verified_at is not null
                          and last_verified_at < date_sub(current_timestamp, interval 7 day))
                  )
                """);
    }

    private int deactivateNonIndiaExternalOpportunities() {
        List<ExistingExternalRow> activeExternal = jdbc.query("""
                select opportunity_id, title, location, description, is_remote
                from opportunities
                where is_active = 1
                  and source_name not in ('CAMPUS_ADMIN', 'CAMPUS_FACULTY')
                """, (rs, row) -> new ExistingExternalRow(
                rs.getLong("opportunity_id"),
                rs.getString("title"),
                rs.getString("location"),
                rs.getString("description"),
                rs.getBoolean("is_remote")));

        int deactivated = 0;
        for (ExistingExternalRow row : activeExternal) {
            boolean eligible = InternshipFilterSupport.isGenuineInternship(row.title(), List.of("internship"))
                    && InternshipFilterSupport.isEligibleInIndia(
                            row.remote(), row.title(), row.location(), row.description());
            if (!eligible) {
                deactivated += jdbc.update(
                        "update opportunities set is_active = 0 where opportunity_id = ?",
                        row.opportunityId());
            }
        }
        return deactivated;
    }

    private Long resolveSystemAdminUserId() {
        List<Long> ids = jdbc.query("""
                select u.user_id
                from users u
                join roles r on r.role_id = u.role_id
                join account_statuses ast on ast.account_status_id = u.account_status_id
                where r.code = 'ADMIN' and ast.code = 'ACTIVE'
                order by u.user_id asc
                limit 1
                """, (rs, row) -> rs.getLong(1));
        if (!ids.isEmpty()) {
            return ids.getFirst();
        }
        List<Long> anyIds = jdbc.query("select user_id from users order by user_id asc limit 1",
                (rs, row) -> rs.getLong(1));
        return anyIds.isEmpty() ? null : anyIds.getFirst();
    }

    private String fingerprint(NormalizedInternship item) {
        String company = item.companyName().trim().toLowerCase(Locale.ROOT);
        String title = item.title().trim().toLowerCase(Locale.ROOT);
        String url = item.applyUrl().trim().toLowerCase(Locale.ROOT);
        return company + "|" + title + "|" + url;
    }

    private record ExistingExternalRow(
            Long opportunityId,
            String title,
            String location,
            String description,
            boolean remote) {
    }
}
