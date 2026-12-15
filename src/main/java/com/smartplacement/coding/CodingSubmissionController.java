package com.smartplacement.coding;

import com.smartplacement.common.response.PageResponse;
import com.smartplacement.security.JwtPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coding")
public class CodingSubmissionController {

    private final CodingSubmissionService submissionService;

    public CodingSubmissionController(CodingSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping("/problems/{slug}/submit")
    public CodingSubmissionResponse submit(
            @PathVariable String slug,
            @Valid @RequestBody CodingSubmissionRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return submissionService.submit(slug, request, principal);
    }

    @GetMapping("/submissions")
    public PageResponse<CodingSubmissionResponse> history(
            @AuthenticationPrincipal JwtPrincipal principal,
            @RequestParam(required = false) String problem,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return submissionService.getHistory(principal, problem, page, size);
    }

    @GetMapping("/problems/{slug}/submissions")
    public PageResponse<CodingSubmissionResponse> problemHistory(
            @PathVariable String slug,
            @AuthenticationPrincipal JwtPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return submissionService.getHistory(principal, slug, page, size);
    }
}
