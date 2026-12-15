package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfSystemProperty(named = "piston.integration", matches = "true")
class PistonLocalIntegrationTest {

    private CodeExecutionProperties properties;
    private CodeExecutionService service;

    @BeforeEach
    void setUp() {
        properties = new CodeExecutionProperties();
        properties.setPistonBaseUrl(System.getProperty("piston.base-url", "http://localhost:2000"));
        RestClient restClient = new CodeExecutionConfiguration().pistonHttpRestClient(properties);
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        beanFactory.addBean(
                "pistonExecutionClient",
                new PistonRestClient(restClient, JsonMapper.builder().build()));
        service = new CodeExecutionService(
                beanFactory.getBeanProvider(PistonExecutionClient.class),
                properties
        );
    }

    @ParameterizedTest
    @MethodSource("languagePrograms")
    void executesSupportedLanguagesWithStandardInput(
            String language,
            String sourceCode,
            String expectedOutput) {
        CodeExecutionResponse response = service.execute(
                new CodeExecutionRequest(language, sourceCode, "piston-input\n")
        );

        assertEquals(CodeExecutionStatus.SUCCESS, response.status());
        assertEquals(expectedOutput, response.stdout());
    }

    @Test
    void reportsCompileAndRuntimeErrorsAndBoundsReturnedOutput() {
        CodeExecutionResponse javaCompileError = service.execute(new CodeExecutionRequest(
                "JAVA",
                "public class Main { public static void main(String[] args) { syntax error; } }",
                ""
        ));
        assertEquals(CodeExecutionStatus.COMPILE_ERROR, javaCompileError.status());
        assertTrue(javaCompileError.compileOutput().length() > 0);

        CodeExecutionResponse compileError = service.execute(new CodeExecutionRequest(
                "C",
                "int main(void) { this is invalid; }",
                ""
        ));
        assertEquals(CodeExecutionStatus.COMPILE_ERROR, compileError.status());
        assertTrue(compileError.compileOutput().length() > 0);

        CodeExecutionResponse runtimeError = service.execute(new CodeExecutionRequest(
                "PYTHON",
                "raise RuntimeError('piston-integration-check')",
                ""
        ));
        assertEquals(CodeExecutionStatus.RUNTIME_ERROR, runtimeError.status());
        assertTrue(runtimeError.stderr().contains("RuntimeError"));

        properties.setMaxOutputCharacters(256);
        CodeExecutionResponse output = service.execute(new CodeExecutionRequest(
                "PYTHON",
                "print('x' * 512)",
                ""
        ));
        assertEquals(256, output.stdout().length());
    }

    @Test
    void mapsPistonRunTimeoutToGatewayTimeout() {
        properties.setRunTimeoutMs(500);

        assertThrows(
                PistonExecutionTimeoutException.class,
                () -> service.execute(new CodeExecutionRequest("PYTHON", "while True: pass", ""))
        );
    }

    private static Stream<Arguments> languagePrograms() {
        return Stream.of(
                Arguments.of(
                        "JAVA",
                        """
                        import java.util.Scanner;
                        public class Main {
                            public static void main(String[] args) {
                                System.out.print("java:" + new Scanner(System.in).nextLine());
                            }
                        }
                        """,
                        "java:piston-input"
                ),
                Arguments.of(
                        "PYTHON",
                        """
                        import sys
                        print("python:" + sys.stdin.readline().strip())
                        """,
                        "python:piston-input\n"
                ),
                Arguments.of(
                        "C",
                        """
                        #include <stdio.h>
                        #include <string.h>
                        int main(void) {
                            char value[64];
                            if (fgets(value, sizeof(value), stdin)) {
                                value[strcspn(value, "\\n")] = 0;
                                printf("c:%s", value);
                            }
                            return 0;
                        }
                        """,
                        "c:piston-input"
                ),
                Arguments.of(
                        "CPP",
                        """
                        #include <iostream>
                        #include <string>
                        int main() {
                            std::string value;
                            std::getline(std::cin, value);
                            std::cout << "cpp:" << value;
                        }
                        """,
                        "cpp:piston-input"
                )
        );
    }
}
