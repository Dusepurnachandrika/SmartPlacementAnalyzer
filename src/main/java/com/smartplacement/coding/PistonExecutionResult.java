package com.smartplacement.coding;

import com.fasterxml.jackson.annotation.JsonProperty;

record PistonExecutionResult(String language, String version, PistonStage compile, PistonStage run) {

    record PistonStage(
            String stdout,
            String stderr,
            String output,
            Double time,
            @JsonProperty("cpu_time") Double cpuTime,
            @JsonProperty("wall_time") Double wallTime,
            Long memory,
            Integer code,
            String signal
    ) {
    }
}
