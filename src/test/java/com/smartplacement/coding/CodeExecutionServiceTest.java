package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;
import org.springframework.beans.factory.ObjectProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CodeExecutionServiceTest {

    @Mock
    private PistonExecutionClient pistonClient;

    @Mock
    private ObjectProvider<PistonExecutionClient> pistonClientProvider;

    private CodeExecutionProperties properties;
    private CodeExecutionService service;

    @BeforeEach
    void setUp() {
        properties = new CodeExecutionProperties();
        lenient().when(pistonClientProvider.getObject()).thenReturn(pistonClient);
        service = new CodeExecutionService(pistonClientProvider, properties);
    }

    @ParameterizedTest
    @MethodSource("supportedLanguages")
    void buildsPinnedPistonRequestsAndReturnsSuccessfulExecution(
            String frontendLanguage,
            String pistonLanguage,
            String version,
            String filename,
            String sourceCode) {
        when(pistonClient.execute(any()))
                .thenReturn(result(null, stageWithPistonTimings("hello", "", 0, 8.5, 12.0)));

        CodeExecutionResponse response = service.execute(
                new CodeExecutionRequest(frontendLanguage, sourceCode, "input")
        );

        ArgumentCaptor<PistonExecutionRequest> requestCaptor =
                ArgumentCaptor.forClass(PistonExecutionRequest.class);
        verify(pistonClient).execute(requestCaptor.capture());
        PistonExecutionRequest request = requestCaptor.getValue();
        assertEquals(pistonLanguage, request.language());
        assertEquals(version, request.version());
        assertEquals(filename, request.files().get(0).name());
        assertEquals(sourceCode, request.files().get(0).content());
        assertEquals("input", request.stdin());
        assertEquals(10_000, request.compileTimeoutMs());
        assertEquals(3_000, request.runTimeoutMs());
        assertTrue(request.runTimeoutMs() <= 3_000);
        assertEquals(512 * 1024 * 1024, request.compileMemoryLimitBytes());
        assertEquals(128 * 1024 * 1024, request.runMemoryLimitBytes());
        assertEquals(CodeExecutionStatus.SUCCESS, response.status());
        assertEquals("hello", response.stdout());
        assertEquals(0, response.exitCode());
        assertEquals(12, response.executionTimeMs());
    }

    @Test
    void reportsCompilationFailureSeparately() {
        when(pistonClient.execute(any()))
                .thenReturn(result(stage("", "missing symbol", 1, 0.2), null));

        CodeExecutionResponse response =
                service.execute(new CodeExecutionRequest("JAVA", "class Main {}", null));

        assertEquals(CodeExecutionStatus.COMPILE_ERROR, response.status());
        assertEquals("missing symbol", response.compileOutput());
        assertEquals(1, response.exitCode());
    }

    @Test
    void identifiesJavaCompilerDiagnosticsReturnedInTheRunStage() {
        when(pistonClient.execute(any()))
                .thenReturn(result(
                        null,
                        stage("", "Main.java:1: error: not a statement", 1, 0.2)
                ));

        CodeExecutionResponse response = service.execute(
                new CodeExecutionRequest("JAVA", "public class Main {}", "")
        );

        assertEquals(CodeExecutionStatus.COMPILE_ERROR, response.status());
        assertEquals("Main.java:1: error: not a statement", response.compileOutput());
        assertEquals("", response.stderr());
    }

    @Test
    void reportsRuntimeFailureAndLimitsReturnedStreams() {
        properties.setMaxOutputCharacters(4);
        service = new CodeExecutionService(pistonClientProvider, properties);
        when(pistonClient.execute(any()))
                .thenReturn(result(null, stageWithPistonTimings("123456", "abcdef", 2, 75.0, 100.0)));

        CodeExecutionResponse response =
                service.execute(new CodeExecutionRequest("PYTHON", "raise Exception()", ""));

        assertEquals(CodeExecutionStatus.RUNTIME_ERROR, response.status());
        assertEquals("1234", response.stdout());
        assertEquals("abcd", response.stderr());
        assertEquals(2, response.exitCode());
        assertEquals(100, response.executionTimeMs());
    }

    @ParameterizedTest
    @MethodSource("oversizedRequests")
    void rejectsInputsAboveUtf8ByteLimits(CodeExecutionRequest request) {
        assertThrows(InvalidCodeExecutionRequestException.class, () -> service.execute(request));
    }

    @Test
    void refusesExecutionWhenDisabledWithoutResolvingPistonClient() {
        properties.setEnabled(false);

        assertThrows(
                CodeExecutionDisabledException.class,
                () -> service.execute(new CodeExecutionRequest("JAVA", "class Main {}", ""))
        );

        verify(pistonClientProvider, never()).getObject();
        verify(pistonClient, never()).execute(any());
    }

    private static Stream<Arguments> supportedLanguages() {
        return Stream.of(
                Arguments.of("JAVA", "java", "15.0.2", "Main.java",
                        "public class Main { public static void main(String[] args) { System.out.println(\"hello\"); } }"),
                Arguments.of("PYTHON", "python", "3.12.0", "main.py", "print(\"hello\")"),
                Arguments.of("C", "c", "10.2.0", "main.c",
                        "#include <stdio.h>\nint main(void) { puts(\"hello\"); return 0; }"),
                Arguments.of("CPP", "c++", "10.2.0", "main.cpp",
                        "#include <iostream>\nint main() { std::cout << \"hello\" << std::endl; }"),
                Arguments.of("JAVASCRIPT", "javascript", "20.11.1", "main.js", "console.log(\"hello\");")
        );
    }

    private static Stream<CodeExecutionRequest> oversizedRequests() {
        return Stream.of(
                new CodeExecutionRequest("JAVA", "é".repeat(32_769), ""),
                new CodeExecutionRequest("JAVA", "class Main {}", "é".repeat(8_193))
        );
    }

    @Test
    void mapsPistonTimeoutAndUnavailableOutcomesWithoutLeakingDetails() {
        when(pistonClient.execute(any())).thenThrow(new PistonExecutionTimeoutException());
        assertThrows(
                PistonExecutionTimeoutException.class,
                () -> service.execute(new CodeExecutionRequest("JAVA", "class Main {}", ""))
        );

        doThrow(new PistonUnavailableException(new IllegalStateException("private")))
                .when(pistonClient).execute(any());
        assertThrows(
                PistonUnavailableException.class,
                () -> service.execute(new CodeExecutionRequest("JAVA", "class Main {}", ""))
        );
    }

    @Test
    void mapsPistonCompileAndRunTimeoutSignalsToGatewayTimeout() {
        when(pistonClient.execute(any()))
                .thenReturn(
                        result(timedOutStage(10_600), null),
                        result(null, timedOutStage(3_200))
                );

        assertThrows(
                PistonExecutionTimeoutException.class,
                () -> service.execute(new CodeExecutionRequest("JAVA", "class Main {}", ""))
        );
        assertThrows(
                PistonExecutionTimeoutException.class,
                () -> service.execute(new CodeExecutionRequest("PYTHON", "while True: pass", ""))
        );
    }

    @Test
    void doesNotClassifyAnEarlyKilledProcessAsATimeout() {
        when(pistonClient.execute(any()))
                .thenReturn(result(null, timedOutStage(100)));

        CodeExecutionResponse response =
                service.execute(new CodeExecutionRequest("PYTHON", "print('done')", ""));

        assertEquals(CodeExecutionStatus.RUNTIME_ERROR, response.status());
    }

    private PistonExecutionResult result(
            PistonExecutionResult.PistonStage compile,
            PistonExecutionResult.PistonStage run) {
        return new PistonExecutionResult("java", "15.0.2", compile, run);
    }

    private PistonExecutionResult.PistonStage stage(String stdout, String stderr, int code, double time) {
        return new PistonExecutionResult.PistonStage(
                stdout, stderr, stdout + stderr, time, null, null, 1024L, code, null);
    }

    private PistonExecutionResult.PistonStage stageWithPistonTimings(
            String stdout,
            String stderr,
            int code,
            double cpuTime,
            double wallTime) {
        return new PistonExecutionResult.PistonStage(
                stdout, stderr, stdout + stderr, null, cpuTime, wallTime, 1024L, code, null);
    }

    private PistonExecutionResult.PistonStage timedOutStage(double wallTime) {
        return new PistonExecutionResult.PistonStage(
                "", "", "", null, null, wallTime, 3_604_000L, null, "SIGKILL");
    }
}
