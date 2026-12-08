package com.smartplacement.coding;

import java.time.LocalDateTime;
import java.util.List;

public record CodingProblemDetailResponse(
        Long id,
        String slug,
        String title,
        String statement,
        CodingDifficulty difficulty,
        CodingPlatformReference platformReference,
        String externalUrl,
        String constraints,
        String inputDescription,
        String outputDescription,
        boolean published,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<CodingTopicSummaryResponse> topics,
        List<CodingProblemExampleResponse> examples,
        List<CodingProblemHintResponse> hints
) {
    public CodingProblemDetailResponse {
        topics = List.copyOf(topics);
        examples = List.copyOf(examples);
        hints = List.copyOf(hints);
    }
}
