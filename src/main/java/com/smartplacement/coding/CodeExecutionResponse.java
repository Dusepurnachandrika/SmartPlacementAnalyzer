package com.smartplacement.coding;

public record CodeExecutionResponse(
        CodeExecutionStatus status,
        String stdout,
        String stderr,
        String compileOutput,
        Integer exitCode,
        Long executionTimeMs
) {
}
