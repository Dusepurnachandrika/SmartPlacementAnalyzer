package com.smartplacement.coding;

public record CodingProblemTopicRow(
        Long problemId,
        Long topicId,
        String topicName,
        String topicSlug
) {
}
