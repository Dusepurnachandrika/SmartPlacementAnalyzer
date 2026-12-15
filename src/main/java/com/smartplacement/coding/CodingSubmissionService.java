package com.smartplacement.coding;

import com.smartplacement.common.response.InvalidPageRequestException;
import com.smartplacement.common.response.PageResponse;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodingSubmissionService {

    private static final int MAX_PAGE_SIZE = 100;

    private final CodingProblemRepository problemRepository;
    private final CodingProblemTestCaseRepository testCaseRepository;
    private final CodingSubmissionRepository submissionRepository;
    private final StudentRepository studentRepository;
    private final CodeExecutionService codeExecutionService;

    public CodingSubmissionService(
            CodingProblemRepository problemRepository,
            CodingProblemTestCaseRepository testCaseRepository,
            CodingSubmissionRepository submissionRepository,
            StudentRepository studentRepository,
            CodeExecutionService codeExecutionService) {
        this.problemRepository = problemRepository;
        this.testCaseRepository = testCaseRepository;
        this.submissionRepository = submissionRepository;
        this.studentRepository = studentRepository;
        this.codeExecutionService = codeExecutionService;
    }

    @Transactional
    public CodingSubmissionResponse submit(
            String slugValue,
            CodingSubmissionRequest request,
            JwtPrincipal principal) {
        CodingProblem problem = problemRepository.findBySlugAndPublishedTrue(slugValue)
                .orElseThrow(() -> new CodingProblemNotFoundException(slugValue));
        Student student = requireStudent(principal);
        if (request.sourceCode().getBytes(StandardCharsets.UTF_8).length > 65_536) {
            throw new InvalidCodeExecutionRequestException("sourceCode exceeds the maximum UTF-8 size");
        }

        List<CodingProblemTestCase> testCases =
                testCaseRepository.findByProblem_IdOrderByTestOrderAsc(problem.getId());
        if (testCases.isEmpty()) {
            throw new InvalidCodingCatalogFilterException(
                    "This problem does not have test cases configured");
        }

        int passed = 0;
        CodingSubmissionVerdict verdict = CodingSubmissionVerdict.ACCEPTED;

        for (CodingProblemTestCase testCase : testCases) {
            CodeExecutionResponse execution;
            try {
                execution = codeExecutionService.execute(new CodeExecutionRequest(
                        request.language(),
                        request.sourceCode(),
                        testCase.getStdin()
                ));
            } catch (PistonExecutionTimeoutException exception) {
                verdict = CodingSubmissionVerdict.EXECUTION_ERROR;
                break;
            } catch (PistonUnavailableException | PistonRequestRejectedException exception) {
                verdict = CodingSubmissionVerdict.EXECUTION_ERROR;
                break;
            }

            if (execution.status() == CodeExecutionStatus.COMPILE_ERROR) {
                verdict = CodingSubmissionVerdict.COMPILATION_ERROR;
                break;
            }
            if (execution.status() == CodeExecutionStatus.RUNTIME_ERROR) {
                verdict = CodingSubmissionVerdict.RUNTIME_ERROR;
                break;
            }
            if (!normalizeOutput(valueOrEmpty(execution.stdout()))
                    .equals(normalizeOutput(testCase.getExpectedOutput()))) {
                verdict = CodingSubmissionVerdict.WRONG_ANSWER;
                break;
            }
            passed++;
        }

        CodingSubmission submission = submissionRepository.save(new CodingSubmission(
                student,
                problem,
                request.language(),
                request.sourceCode(),
                verdict,
                passed,
                testCases.size()
        ));
        return toResponse(submission);
    }

    @Transactional(readOnly = true)
    public PageResponse<CodingSubmissionResponse> getHistory(
            JwtPrincipal principal,
            String slug,
            int page,
            int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPageRequestException();
        }
        Student student = requireStudent(principal);
        Page<CodingSubmission> submissions;
        if (slug == null || slug.isBlank()) {
            submissions = submissionRepository.findByStudent_IdOrderBySubmittedAtDescIdDesc(
                    student.getId(), PageRequest.of(page, size, Sort.unsorted()));
        } else {
            CodingProblem problem = problemRepository.findBySlugAndPublishedTrue(slug)
                    .orElseThrow(() -> new CodingProblemNotFoundException(slug));
            submissions = submissionRepository.findByStudent_IdAndProblem_IdOrderBySubmittedAtDescIdDesc(
                    student.getId(), problem.getId(), PageRequest.of(page, size, Sort.unsorted()));
        }
        return PageResponse.of(submissions,
                submissions.getContent().stream().map(this::toResponse).toList());
    }

    private Student requireStudent(JwtPrincipal principal) {
        if (principal == null) {
            throw new AccessDeniedException("Access denied");
        }
        return studentRepository.findOneByUser_Id(principal.userId())
                .orElseThrow(() -> new AccessDeniedException("A student profile is required"));
    }

    private String normalizeOutput(String value) {
        String normalized = value.replace("\r\n", "\n");
        // Ignore one final line terminator, but preserve all spaces and additional blank lines.
        return normalized.endsWith("\n")
                ? normalized.substring(0, normalized.length() - 1)
                : normalized;
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }

    private CodingSubmissionResponse toResponse(CodingSubmission submission) {
        return new CodingSubmissionResponse(
                submission.getId(),
                submission.getProblem().getSlug(),
                submission.getLanguage(),
                submission.getVerdict(),
                submission.getPassedTestCases(),
                submission.getTotalTestCases(),
                submission.getSubmittedAt()
        );
    }
}
