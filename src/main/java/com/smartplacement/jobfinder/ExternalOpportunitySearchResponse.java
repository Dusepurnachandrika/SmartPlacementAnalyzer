package com.smartplacement.jobfinder;

import java.util.List;

public record ExternalOpportunitySearchResponse(
        List<ExternalOpportunityResponse> jobs,
        int page,
        int pageSize,
        int totalCount,
        String source) {
}
