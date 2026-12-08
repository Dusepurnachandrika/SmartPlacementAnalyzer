package com.smartplacement.coding;

import java.time.LocalDateTime;
import java.util.List;

public record CodingProblemSummaryResponse(
        Long id,
        String slug,
        String title,
        CodingDifficulty difficulty,
        CodingPlatformReference platformReference,
        String externalUrl,
        List<CodingTopicSummaryResponse> topics,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public CodingProblemSummaryResponse {
        topics = List.copyOf(topics);
    }
}
