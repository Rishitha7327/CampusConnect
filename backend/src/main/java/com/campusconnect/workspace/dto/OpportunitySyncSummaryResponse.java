package com.campusconnect.workspace.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record OpportunitySyncSummaryResponse(
        LocalDateTime syncedAt,
        int totalFetched,
        int accepted,
        int rejected,
        int upserted,
        int deduplicated,
        int expiredMarked,
        int ineligibleDeactivated,
        Map<String, Integer> fetchedByProvider,
        Map<String, Integer> acceptedByProvider,
        Map<String, Integer> rejectionReasons,
        Map<String, String> errorsByProvider) {
}
