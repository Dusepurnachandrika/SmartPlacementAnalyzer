package com.smartplacement.coding;

public record CodingProblemExampleResponse(
        int order,
        String input,
        String expectedOutput,
        String explanation
) {
}
