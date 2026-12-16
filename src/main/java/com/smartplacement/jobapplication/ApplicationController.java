package com.smartplacement.jobapplication;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.common.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse apply(
            @Valid @RequestBody ApplicationRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.apply(principal, request);
    }

    @PostMapping("/external")
    @ResponseStatus(HttpStatus.CREATED)
    public ApplicationResponse trackExternal(
            @Valid @RequestBody ExternalApplicationRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.trackExternal(principal, request);
    }

    @GetMapping
    public List<ApplicationResponse> getAll(@AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.getAll(principal);
    }

    @GetMapping("/page")
    public PageResponse<ApplicationResponse> getPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) ApplicationSource source,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Page<ApplicationResponse> applications = status == null && source == null
                ? applicationService.getPage(principal, page, size)
                : applicationService.getPage(principal, page, size, status, source);
        return PageResponse.of(applications, applications.getContent());
    }

    @GetMapping("/{id}")
    public ApplicationResponse getById(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.getById(id, principal);
    }

    @PatchMapping("/{id}/status")
    public ApplicationResponse updateStatus(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ApplicationStatusRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.updateStatus(id, request, principal);
    }

    @PatchMapping("/{id}/withdraw")
    public ApplicationResponse withdraw(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.withdraw(id, principal);
    }

    @PatchMapping("/{id}/details")
    public ApplicationResponse updateDetails(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ApplicationDetailsRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return applicationService.updateDetails(id, request, principal);
    }
}
