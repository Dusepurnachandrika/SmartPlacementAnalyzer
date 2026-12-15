package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.UserRole;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class CodingSubmissionServiceTest {

    @Mock private CodingProblemRepository problemRepository;
    @Mock private CodingProblemTestCaseRepository testCaseRepository;
    @Mock private CodingSubmissionRepository submissionRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private CodeExecutionService codeExecutionService;

    private CodingSubmissionService service;
    private CodingProblem problem;
    private Student student;
    private JwtPrincipal principal;

    @BeforeEach
    void setUp() {
        service = new CodingSubmissionService(
                problemRepository,
                testCaseRepository,
                submissionRepository,
                studentRepository,
                codeExecutionService
        );
        problem = mock(CodingProblem.class);
        student = mock(Student.class);
        lenient().when(problem.getId()).thenReturn(7L);
        lenient().when(problem.getSlug()).thenReturn("find-pair-target-sum");
        lenient().when(student.getId()).thenReturn(4L);
        principal = new JwtPrincipal(11L, "student@example.com", UserRole.STUDENT);
        lenient().when(problemRepository.findBySlugAndPublishedTrue("find-pair-target-sum"))
                .thenReturn(Optional.of(problem));
        lenient().when(studentRepository.findOneByUser_Id(11L)).thenReturn(Optional.of(student));
    }

    @Test
    void acceptsSubmissionWhenEveryTestCaseMatches() {
        CodingProblemTestCase testCase =
                new CodingProblemTestCase(problem, 1, "2 7\n9\n", "[0, 1]");
        when(testCaseRepository.findByProblem_IdOrderByTestOrderAsc(7L))
                .thenReturn(List.of(testCase));
        when(codeExecutionService.execute(any())).thenReturn(
                new CodeExecutionResponse(CodeExecutionStatus.SUCCESS, "[0, 1]\n", "", "", 0, 5L)
        );
        CodingSubmission saved =
                submissionWithVerdict(CodingSubmissionVerdict.ACCEPTED, 1);
        when(submissionRepository.save(any())).thenReturn(saved);

        CodingSubmissionResponse response = service.submit(
                "find-pair-target-sum",
                new CodingSubmissionRequest("JAVA", "public class Main {}"),
                principal
        );

        assertEquals(CodingSubmissionVerdict.ACCEPTED, response.verdict());
        assertEquals(1, response.passedTestCases());
        assertEquals(1, response.totalTestCases());
    }

    @Test
    void reportsWrongAnswerForIncorrectLeadingWhitespace() {
        CodingSubmissionResponse response = submitWithOutput("answer", " answer");

        assertEquals(CodingSubmissionVerdict.WRONG_ANSWER, response.verdict());
    }

    @Test
    void reportsWrongAnswerForIncorrectTrailingWhitespace() {
        CodingSubmissionResponse response = submitWithOutput("answer", "answer ");

        assertEquals(CodingSubmissionVerdict.WRONG_ANSWER, response.verdict());
    }

    @Test
    void acceptsEquivalentLfAndCrlfLineEndings() {
        CodingSubmissionResponse response = submitWithOutput("first\nsecond", "first\r\nsecond");

        assertEquals(CodingSubmissionVerdict.ACCEPTED, response.verdict());
    }

    @Test
    void acceptsOneOptionalTrailingNewlineInActualOutput() {
        CodingSubmissionResponse response = submitWithOutput("answer", "answer\n");

        assertEquals(CodingSubmissionVerdict.ACCEPTED, response.verdict());
    }

    @Test
    void acceptsOneOptionalTrailingNewlineInExpectedOutput() {
        CodingSubmissionResponse response = submitWithOutput("answer\n", "answer");

        assertEquals(CodingSubmissionVerdict.ACCEPTED, response.verdict());
    }

    @Test
    void acceptsExactOutput() {
        CodingSubmissionResponse response = submitWithOutput("answer", "answer");

        assertEquals(CodingSubmissionVerdict.ACCEPTED, response.verdict());
    }

    @Test
    void reportsWrongAnswerAndStopsAtFirstMismatch() {
        CodingProblemTestCase first =
                new CodingProblemTestCase(problem, 1, "input\n", "expected");
        CodingProblemTestCase second =
                new CodingProblemTestCase(problem, 2, "input2\n", "expected2");
        when(testCaseRepository.findByProblem_IdOrderByTestOrderAsc(7L))
                .thenReturn(List.of(first, second));
        when(codeExecutionService.execute(any())).thenReturn(
                new CodeExecutionResponse(
                        CodeExecutionStatus.SUCCESS,
                        "hidden-test-input",
                        "hidden-test-error",
                        "compiler-internal-output",
                        0,
                        5L
                )
        );
        CodingSubmission saved =
                submissionWithVerdict(CodingSubmissionVerdict.WRONG_ANSWER, 0);
        when(submissionRepository.save(any())).thenReturn(saved);

        CodingSubmissionResponse response = service.submit(
                "find-pair-target-sum",
                new CodingSubmissionRequest("PYTHON", "print('wrong')"),
                principal
        );

        assertEquals(CodingSubmissionVerdict.WRONG_ANSWER, response.verdict());
        assertEquals(0, response.passedTestCases());
        verify(codeExecutionService).execute(any());
        String responseJson = JsonMapper.builder().build().writeValueAsString(response);
        assertFalse(responseJson.contains("hidden-test-input"));
        assertFalse(responseJson.contains("hidden-test-error"));
        assertFalse(responseJson.contains("compiler-internal-output"));
        assertFalse(responseJson.contains("\"stdout\""));
        assertFalse(responseJson.contains("\"stderr\""));
        assertFalse(responseJson.contains("\"compileOutput\""));
    }

    @Test
    void reportsCompilationFailureAndDoesNotValidateLaterCases() {
        CodingProblemTestCase testCase =
                new CodingProblemTestCase(problem, 1, "", "output");
        when(testCaseRepository.findByProblem_IdOrderByTestOrderAsc(7L))
                .thenReturn(List.of(testCase));
        when(codeExecutionService.execute(any())).thenReturn(
                new CodeExecutionResponse(
                        CodeExecutionStatus.COMPILE_ERROR,
                        "",
                        "",
                        "Main.java: syntax error",
                        1,
                        3L
                )
        );
        CodingSubmission saved =
                submissionWithVerdict(CodingSubmissionVerdict.COMPILATION_ERROR, 0);
        when(submissionRepository.save(any())).thenReturn(saved);

        CodingSubmissionResponse response = service.submit(
                "find-pair-target-sum",
                new CodingSubmissionRequest("JAVA", "invalid"),
                principal
        );

        assertEquals(CodingSubmissionVerdict.COMPILATION_ERROR, response.verdict());
        assertEquals(0, response.passedTestCases());
    }

    @Test
    void requiresAStudentProfileForSubmission() {
        when(studentRepository.findOneByUser_Id(11L)).thenReturn(Optional.empty());
        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.submit(
                        "find-pair-target-sum",
                        new CodingSubmissionRequest("PYTHON", "print(1)"),
                        principal
                ));
    }

    private CodingSubmissionResponse submitWithOutput(String expectedOutput, String actualOutput) {
        CodingProblemTestCase testCase =
                new CodingProblemTestCase(problem, 1, "input\n", expectedOutput);
        when(testCaseRepository.findByProblem_IdOrderByTestOrderAsc(7L))
                .thenReturn(List.of(testCase));
        when(codeExecutionService.execute(any())).thenReturn(
                new CodeExecutionResponse(CodeExecutionStatus.SUCCESS, actualOutput, "", "", 0, 5L)
        );
        when(submissionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        return service.submit(
                "find-pair-target-sum",
                new CodingSubmissionRequest("JAVA", "public class Main {}"),
                principal
        );
    }

    private CodingSubmission submissionWithVerdict(
            CodingSubmissionVerdict verdict,
            int passedTestCases) {
        return new CodingSubmission(
                student,
                problem,
                "JAVA",
                "code",
                verdict,
                passedTestCases,
                1
        );
    }
}
