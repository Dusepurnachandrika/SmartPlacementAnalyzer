package com.smartplacement.job;

import com.smartplacement.company.CompanyCategory;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.common.response.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final JobSkillMatchService jobSkillMatchService;

    public JobController(JobService jobService, JobSkillMatchService jobSkillMatchService) {
        this.jobService = jobService;
        this.jobSkillMatchService = jobSkillMatchService;
    }

    @GetMapping
    public List<JobResponse> getJobs(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) @Positive Long companyId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) OpportunityType opportunityType,
            @RequestParam(required = false) CompanyCategory companyCategory,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) ExperienceRequirement experienceRequirement,
            @RequestParam(required = false) String targetRole,
            @RequestParam(required = false) String skills,
            @RequestParam(required = false) String location,
            @AuthenticationPrincipal JwtPrincipal principal) {
        List<Job> jobs = hasDiscoveryFilters(
                opportunityType, companyCategory, workMode, experienceRequirement, targetRole, skills, location)
                ? jobService.searchJobs(
                        status, companyId, keyword, opportunityType, companyCategory, workMode,
                        experienceRequirement, targetRole, skills, location, principal)
                : jobService.searchJobs(status, companyId, keyword, principal);
        return jobs.stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/page")
    public PageResponse<JobResponse> getJobsPage(
            @RequestParam(required = false) JobStatus status,
            @RequestParam(required = false) @Positive Long companyId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) OpportunityType opportunityType,
            @RequestParam(required = false) CompanyCategory companyCategory,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(required = false) ExperienceRequirement experienceRequirement,
            @RequestParam(required = false) String targetRole,
            @RequestParam(required = false) String skills,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        Page<Job> jobs = hasDiscoveryFilters(
                opportunityType, companyCategory, workMode, experienceRequirement, targetRole, skills, location)
                ? jobService.searchJobsPage(
                        status, companyId, keyword, opportunityType, companyCategory, workMode,
                        experienceRequirement, targetRole, skills, location, page, size, principal)
                : jobService.searchJobsPage(status, companyId, keyword, page, size, principal);
        return PageResponse.of(jobs, jobs.getContent().stream().map(this::toResponse).toList());
    }

    @GetMapping("/{id}")
    public JobResponse getJobById(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(jobService.getJobById(id, principal));
    }

    @GetMapping("/{jobId}/skill-match")
    public JobSkillMatchResponse getSkillMatch(
            @PathVariable @Positive Long jobId,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return jobSkillMatchService.analyze(jobId, principal);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public JobResponse createJob(
            @Valid @RequestBody JobRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(jobService.createJob(request, principal));
    }

    @PutMapping("/{id}")
    public JobResponse updateJob(
            @PathVariable @Positive Long id,
            @Valid @RequestBody JobRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(jobService.updateJob(id, request, principal));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJob(
            @PathVariable @Positive Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        jobService.deleteJob(id, principal);
    }

    private JobResponse toResponse(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getCompany().getId(),
                job.getCompany().getCompanyName(),
                job.getDescription(),
                job.getLocation(),
                job.getJobType(),
                job.getMinimumCgpa(),
                job.getRequiredSkills(),
                job.getSalaryMin(),
                job.getSalaryMax(),
                job.getApplicationDeadline(),
                job.getStatus(),
                job.getCreatedAt(),
                job.getOpportunityType(),
                job.getCompanyCategory(),
                job.getWorkMode(),
                job.getExperienceRequirement(),
                job.getInternshipDuration(),
                job.getStipendAmount(),
                job.getStipendCurrency(),
                job.getEligibility()
        );
    }

    private boolean hasDiscoveryFilters(
            OpportunityType opportunityType,
            CompanyCategory companyCategory,
            WorkMode workMode,
            ExperienceRequirement experienceRequirement,
            String targetRole,
            String skills,
            String location) {
        return opportunityType != null
                || companyCategory != null
                || workMode != null
                || experienceRequirement != null
                || targetRole != null
                || skills != null
                || location != null;
    }
}
