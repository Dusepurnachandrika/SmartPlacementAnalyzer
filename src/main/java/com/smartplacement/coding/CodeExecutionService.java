package com.smartplacement.coding;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class CodeExecutionService {

    private static final int MAX_SOURCE_BYTES = 65_536;
    private static final int MAX_STDIN_BYTES = 16_384;

    private final ObjectProvider<PistonExecutionClient> pistonClientProvider;
    private final CodeExecutionProperties properties;

    public CodeExecutionService(
            ObjectProvider<PistonExecutionClient> pistonClientProvider,
            CodeExecutionProperties properties) {
        this.pistonClientProvider = pistonClientProvider;
        this.properties = properties;
    }

    public CodeExecutionResponse execute(CodeExecutionRequest request) {
        if (!properties.isEnabled()) {
            throw new CodeExecutionDisabledException();
        }
        String sourceCode = request.sourceCode();
        String stdin = request.stdin() == null ? "" : request.stdin();
        if (sourceCode.getBytes(StandardCharsets.UTF_8).length > MAX_SOURCE_BYTES) {
            throw new InvalidCodeExecutionRequestException("sourceCode exceeds the maximum UTF-8 size");
        }
        if (stdin.getBytes(StandardCharsets.UTF_8).length > MAX_STDIN_BYTES) {
            throw new InvalidCodeExecutionRequestException("stdin exceeds the maximum UTF-8 size");
        }

        Language language = Language.fromIdentifier(request.language());
        PistonExecutionRequest pistonRequest = new PistonExecutionRequest(
                language.pistonLanguage,
                language.version,
                java.util.List.of(new PistonExecutionRequest.PistonFile(language.filename, sourceCode)),
                stdin,
                properties.getCompileTimeoutMs(),
                properties.getRunTimeoutMs(),
                properties.getCompileMemoryLimitMb() * 1024 * 1024,
                properties.getRunMemoryLimitMb() * 1024 * 1024
        );
        PistonExecutionResult result = pistonClientProvider.getObject().execute(pistonRequest);
        return toResponse(result, language);
    }

    private CodeExecutionResponse toResponse(PistonExecutionResult result, Language language) {
        PistonExecutionResult.PistonStage compile = result.compile();
        PistonExecutionResult.PistonStage run = result.run();
        if (isTimedOut(compile, properties.getCompileTimeoutMs())) {
            throw new PistonExecutionTimeoutException();
        }
        if (compile != null && isFailure(compile)) {
            return new CodeExecutionResponse(
                    CodeExecutionStatus.COMPILE_ERROR,
                    "",
                    "",
                    truncate(combineOutput(compile.stdout(), compile.stderr()), properties.getMaxOutputCharacters()),
                    compile.code(),
                    executionTimeMs(compile)
            );
        }
        if (run == null) {
            throw new PistonUnavailableException();
        }
        if (isTimedOut(run, properties.getRunTimeoutMs())) {
            throw new PistonExecutionTimeoutException();
        }
        // Piston reports Java source-mode compiler diagnostics in the run stage.
        if (language == Language.JAVA && isJavaCompilationFailure(run)) {
            return new CodeExecutionResponse(
                    CodeExecutionStatus.COMPILE_ERROR,
                    "",
                    "",
                    truncate(valueOrEmpty(run.stderr()), properties.getMaxOutputCharacters()),
                    run.code(),
                    executionTimeMs(run)
            );
        }
        CodeExecutionStatus status = isFailure(run)
                ? CodeExecutionStatus.RUNTIME_ERROR
                : CodeExecutionStatus.SUCCESS;
        return new CodeExecutionResponse(
                status,
                truncate(valueOrEmpty(run.stdout()), properties.getMaxOutputCharacters()),
                truncate(valueOrEmpty(run.stderr()), properties.getMaxOutputCharacters()),
                compile == null
                        ? ""
                        : truncate(combineOutput(compile.stdout(), compile.stderr()), properties.getMaxOutputCharacters()),
                run.code(),
                executionTimeMs(run)
        );
    }

    private boolean isJavaCompilationFailure(PistonExecutionResult.PistonStage stage) {
        return stage.code() != null
                && stage.code() != 0
                && stage.stderr() != null
                && stage.stderr().lines()
                        .anyMatch(line -> line.contains("Main.java") && line.contains("error:"));
    }

    private boolean isTimedOut(PistonExecutionResult.PistonStage stage, int timeoutMs) {
        return stage != null
                && "SIGKILL".equalsIgnoreCase(stage.signal())
                && stage.wallTime() != null
                && stage.wallTime() >= timeoutMs;
    }

    private boolean isFailure(PistonExecutionResult.PistonStage stage) {
        return (stage.code() != null && stage.code() != 0)
                || (stage.signal() != null && !stage.signal().isBlank());
    }

    private Long executionTimeMs(PistonExecutionResult.PistonStage stage) {
        if (stage.wallTime() != null) {
            return Math.max(0, Math.round(stage.wallTime()));
        }
        if (stage.cpuTime() != null) {
            return Math.max(0, Math.round(stage.cpuTime()));
        }
        return stage.time() == null ? null : Math.max(0, Math.round(stage.time() * 1000));
    }

    private String combineOutput(String stdout, String stderr) {
        if (stdout == null || stdout.isEmpty()) {
            return valueOrEmpty(stderr);
        }
        if (stderr == null || stderr.isEmpty()) {
            return stdout;
        }
        return stdout + stderr;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private String truncate(String value, int maxCharacters) {
        int codePointCount = value.codePointCount(0, value.length());
        return codePointCount <= maxCharacters
                ? value
                : value.substring(0, value.offsetByCodePoints(0, maxCharacters));
    }

    private enum Language {
        JAVA("JAVA", "java", "15.0.2", "Main.java"),
        PYTHON("PYTHON", "python", "3.12.0", "main.py"),
        C("C", "c", "10.2.0", "main.c"),
        CPP("CPP", "c++", "10.2.0", "main.cpp"),
        JAVASCRIPT("JAVASCRIPT", "javascript", "20.11.1", "main.js");

        private final String identifier;
        private final String pistonLanguage;
        private final String version;
        private final String filename;

        Language(String identifier, String pistonLanguage, String version, String filename) {
            this.identifier = identifier;
            this.pistonLanguage = pistonLanguage;
            this.version = version;
            this.filename = filename;
        }

        private static Language fromIdentifier(String value) {
            for (Language language : values()) {
                if (language.identifier.equals(value.toUpperCase(Locale.ROOT))) {
                    return language;
                }
            }
            throw new InvalidCodeExecutionRequestException("Unsupported language");
        }
    }
}
