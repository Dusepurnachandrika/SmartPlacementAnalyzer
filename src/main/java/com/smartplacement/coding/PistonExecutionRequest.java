package com.smartplacement.coding;

import java.util.List;

record PistonExecutionRequest(
        String language,
        String version,
        List<PistonFile> files,
        String stdin,
        int compileTimeoutMs,
        int runTimeoutMs,
        int compileMemoryLimitBytes,
        int runMemoryLimitBytes
) {
    record PistonFile(String name, String content) {
    }
}
