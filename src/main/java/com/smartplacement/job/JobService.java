package com.smartplacement.job;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyCategory;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.company.CompanyService;
import com.smartplacement.common.response.InvalidPageRequestException;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final CompanyService companyService;
    private final CompanyRepository companyRepository;

    public JobService(
            JobRepository jobRepository,
            CompanyService companyService,
            CompanyRepository companyRepository) {
        this.jobRepository = jobRepository;
        this.companyService = companyService;
        this.companyRepository = companyRepository;
    }

    @Transactional
    public Job createJob(JobRequest request, JwtPrincipal principal) {
        requireJobWriter(principal);
        Company company = companyForJobRequest(request, principal);
        Job job = new Job();
        applyRequest(job, request, company);
        return jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public Job getJobById(Long id, JwtPrincipal principal) {
        if (principal.role() == UserRole.COMPANY) {
            Company company = requireAssignedCompany(principal);
            return jobRepository.findByIdAndCompany_Id(id, company.getId())
                    .orElseThrow(() -> new JobNotFoundException(id));
        }
        requireJobReader(principal);
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    @Transactional
    public Job updateJob(Long id, JobRequest request, JwtPrincipal principal) {
        requireJobWriter(principal);
        Job job = findJobForWrite(id, principal);
        Company company = companyForJobRequest(request, principal);
        applyRequest(job, request, company);
        return jobRepository.save(job);
    }

    @Transactional
    public void deleteJob(Long id, JwtPrincipal principal) {
        requireJobWriter(principal);
        jobRepository.delete(findJobForWrite(id, principal));
    }

    @Transactional(readOnly = true)
    public List<Job> searchJobs(
            JobStatus status,
            Long companyId,
            String keyword,
            JwtPrincipal principal) {
        return searchJobs(status, companyId, keyword, null, null, null, null, null, null, null, principal);
    }

    @Transactional(readOnly = true)
    public List<Job> searchJobs(
            JobStatus status,
            Long companyId,
            String keyword,
            OpportunityType opportunityType,
            CompanyCategory companyCategory,
            WorkMode workMode,
            ExperienceRequirement experienceRequirement,
            String targetRole,
            String skills,
            String location,
            JwtPrincipal principal) {
        requireJobReader(principal);
        Long effectiveCompanyId = principal.role() == UserRole.COMPANY
                ? requireAssignedCompany(principal).getId()
                : companyId;
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return jobRepository.searchOpportunities(
                status,
                effectiveCompanyId,
                normalizedKeyword,
                opportunityType,
                companyCategory,
                workMode,
                experienceRequirement,
                normalize(targetRole),
                normalize(skills),
                normalize(location)
        );
    }

    @Transactional(readOnly = true)
    public Page<Job> searchJobsPage(
            JobStatus status,
            Long companyId,
            String keyword,
            int pageNumber,
            int pageSize,
            JwtPrincipal principal) {
        return searchJobsPage(
                status, companyId, keyword, null, null, null, null, null, null, null,
                pageNumber, pageSize, principal);
    }

    @Transactional(readOnly = true)
    public Page<Job> searchJobsPage(
            JobStatus status,
            Long companyId,
            String keyword,
            OpportunityType opportunityType,
            CompanyCategory companyCategory,
            WorkMode workMode,
            ExperienceRequirement experienceRequirement,
            String targetRole,
            String skills,
            String location,
            int pageNumber,
            int pageSize,
            JwtPrincipal principal) {
        requireJobReader(principal);
        Pageable pageable = boundedPageRequest(pageNumber, pageSize);
        Long effectiveCompanyId = principal.role() == UserRole.COMPANY
                ? requireAssignedCompany(principal).getId()
                : companyId;
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return jobRepository.searchOpportunities(
                status,
                effectiveCompanyId,
                normalizedKeyword,
                opportunityType,
                companyCategory,
                workMode,
                experienceRequirement,
                normalize(targetRole),
                normalize(skills),
                normalize(location),
                pageable
        );
    }

    private Pageable boundedPageRequest(int pageNumber, int pageSize) {
        if (pageNumber < 0 || pageSize < 1 || pageSize > 100) {
            throw new InvalidPageRequestException();
        }
        return PageRequest.of(pageNumber, pageSize);
    }

    private Job findJobForWrite(Long id, JwtPrincipal principal) {
        if (principal.role() == UserRole.COMPANY) {
            Company company = requireAssignedCompany(principal);
            return jobRepository.findByIdAndCompany_Id(id, company.getId())
                    .orElseThrow(() -> new JobNotFoundException(id));
        }
        return jobRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(id));
    }

    private Company requireAssignedCompany(JwtPrincipal principal) {
        Long userId = principal.userId();
        if (userId == null || userId <= 0) {
            throw new AccessDeniedException("Access denied");
        }
        return companyRepository.findByUser_Id(userId)
                .orElseThrow(() -> new AccessDeniedException("No Company is assigned to this user"));
    }

    private Company companyForJobRequest(JobRequest request, JwtPrincipal principal) {
        if (principal.role() == UserRole.COMPANY) {
            return requireAssignedCompany(principal);
        }
        Long companyId = request.companyId();
        if (companyId == null) {
            throw new InvalidJobRequestException("companyId: must not be null");
        }
        return companyService.getCompanyById(companyId);
    }

    private void requireJobWriter(JwtPrincipal principal) {
        if (principal.role() != UserRole.COMPANY && principal.role() != UserRole.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requireJobReader(JwtPrincipal principal) {
        if (principal.role() != UserRole.COMPANY
                && principal.role() != UserRole.STUDENT
                && principal.role() != UserRole.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void applyRequest(Job job, JobRequest request, Company company) {
        job.setTitle(request.title());
        job.setCompany(company);
        job.setDescription(request.description());
        job.setLocation(request.location());
        job.setJobType(request.jobType());
        job.setMinimumCgpa(request.minimumCgpa());
        job.setRequiredSkills(request.requiredSkills());
        job.setSalaryMin(request.salaryMin());
        job.setSalaryMax(request.salaryMax());
        job.setApplicationDeadline(request.applicationDeadline());
        job.setStatus(request.status());
        job.setOpportunityType(request.opportunityType() == null
                ? (request.jobType() == JobType.INTERNSHIP ? OpportunityType.INTERNSHIP : OpportunityType.JOB)
                : request.opportunityType());
        job.setWorkMode(request.workMode());
        job.setExperienceRequirement(request.experienceRequirement());
        job.setInternshipDuration(request.internshipDuration());
        job.setStipendAmount(request.stipendAmount());
        job.setStipendCurrency(request.stipendCurrency());
        job.setEligibility(request.eligibility());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
