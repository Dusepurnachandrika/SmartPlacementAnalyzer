package com.smartplacement.coding;

public record CodingTopicResponse(
        Long id,
        String name,
        String slug,
        Long problemCount
) {
}
