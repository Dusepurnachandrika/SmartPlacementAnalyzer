package com.smartplacement.coding;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.security.JwtTokenService;
import com.smartplacement.security.RestSecurityErrorHandler;
import com.smartplacement.security.SecurityConfig;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(controllers = {CodeExecutionController.class, CodingSubmissionController.class})
@Import({
        SecurityConfig.class,
        JwtTokenService.class,
        RestSecurityErrorHandler.class,
        CodeExecutionExceptionHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=a-test-signing-key-with-at-least-32-bytes")
class CodeExecutionSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CodeExecutionService codeExecutionService;

    @MockitoBean
    private CodingSubmissionService codingSubmissionService;

    @Test
    void endpointRequiresStudentRole() throws Exception {
        when(codeExecutionService.execute(new CodeExecutionRequest("JAVA", "class Main {}", "")))
                .thenReturn(new CodeExecutionResponse(CodeExecutionStatus.SUCCESS, "ok", "", "", 0, 1L));

        mockMvc.perform(post("/api/coding/execute")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType("application/json")
                        .content("{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.stdout").value("ok"))
                .andExpect(jsonPath("$.executionTimeMs").value(1));

        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            mockMvc.perform(post("/api/coding/execute")
                            .header("Authorization", "Bearer " + tokenFor(role))
                            .contentType("application/json")
                            .content("{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}"))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(post("/api/coding/execute")
                        .contentType("application/json")
                        .content("{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void serializesRuntimeErrorTimingInExecutionResponse() throws Exception {
        when(codeExecutionService.execute(new CodeExecutionRequest("PYTHON", "print(1 / 0)", "")))
                .thenReturn(new CodeExecutionResponse(
                        CodeExecutionStatus.RUNTIME_ERROR, "", "ZeroDivisionError", "", 1, 21L));

        postJson("Bearer " + tokenFor(UserRole.STUDENT),
                "{\"language\":\"PYTHON\",\"sourceCode\":\"print(1 / 0)\",\"stdin\":\"\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RUNTIME_ERROR"))
                .andExpect(jsonPath("$.stderr").value("ZeroDivisionError"))
                .andExpect(jsonPath("$.exitCode").value(1))
                .andExpect(jsonPath("$.executionTimeMs").value(21));
    }

    @Test
    void rejectsEmptySourceUnsupportedLanguageAndOversizedInputs() throws Exception {
        String student = "Bearer " + tokenFor(UserRole.STUDENT);
        postJson(student, "{\"language\":\"JAVA\",\"sourceCode\":\"  \"}")
                .andExpect(status().isBadRequest());
        postJson(student, "{\"language\":\"RUBY\",\"sourceCode\":\"puts 1\"}")
                .andExpect(status().isBadRequest());

        postJson(student, objectMapper.writeValueAsString(
                new CodeExecutionRequest("JAVA", "x".repeat(65_537), "")
        )).andExpect(status().isBadRequest());
        postJson(student, objectMapper.writeValueAsString(
                new CodeExecutionRequest("JAVA", "class Main {}", "x".repeat(16_385))
        )).andExpect(status().isBadRequest());
    }

    @Test
    void hidesPistonConnectionFailuresAndTimeoutDetails() throws Exception {
        when(codeExecutionService.execute(new CodeExecutionRequest("JAVA", "class Main {}", "")))
                .thenThrow(new PistonExecutionTimeoutException());
        postJson("Bearer " + tokenFor(UserRole.STUDENT),
                "{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}")
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.detail").value("Code execution service timed out"));

        doThrow(new PistonUnavailableException(new IllegalStateException("internal host detail")))
                .when(codeExecutionService).execute(new CodeExecutionRequest("JAVA", "class Main {}", ""));
        postJson("Bearer " + tokenFor(UserRole.STUDENT),
                "{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Code execution service is unavailable"));
    }

    @Test
    void hidesPistonRequestRejectionDetails() throws Exception {
        when(codeExecutionService.execute(new CodeExecutionRequest("JAVA", "class Main {}", "")))
                .thenThrow(new PistonRequestRejectedException());

        postJson("Bearer " + tokenFor(UserRole.STUDENT),
                "{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail")
                        .value("Code execution service rejected the execution request"));
    }

    @Test
    void returnsServiceUnavailableWhenExecutionIsDisabledForExecuteAndSubmit() throws Exception {
        when(codeExecutionService.execute(new CodeExecutionRequest("JAVA", "class Main {}", "")))
                .thenThrow(new CodeExecutionDisabledException());
        when(codingSubmissionService.submit(
                eq("find-pair-target-sum"),
                any(),
                any()))
                .thenThrow(new CodeExecutionDisabledException());
        String authorization = "Bearer " + tokenFor(UserRole.STUDENT);

        postJson(authorization, "{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\",\"stdin\":\"\"}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Code execution is temporarily disabled"));

        mockMvc.perform(post("/api/coding/problems/find-pair-target-sum/submit")
                        .header("Authorization", authorization)
                        .contentType("application/json")
                        .content("{\"language\":\"JAVA\",\"sourceCode\":\"class Main {}\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Code execution is temporarily disabled"));
    }

    private org.springframework.test.web.servlet.ResultActions postJson(String authorization, String json)
            throws Exception {
        return mockMvc.perform(post("/api/coding/execute")
                .header("Authorization", authorization)
                .contentType("application/json")
                .content(json));
    }

    private String tokenFor(UserRole role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getEmail()).thenReturn("student@example.com");
        when(user.getRole()).thenReturn(role);
        return jwtTokenService.generateToken(user);
    }
}
