package com.campusconnect.workspace.dto;

import java.util.List;

public record OpportunityPageResponse(
        List<OpportunityResponse> opportunities,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public OpportunityPageResponse {
        opportunities = opportunities == null ? List.of() : List.copyOf(opportunities);
    }
}
