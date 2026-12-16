package com.smartplacement.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyNotFoundException;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.company.CompanyService;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CompanyService companyService;

    @Mock
    private CompanyRepository companyRepository;

    @InjectMocks
    private JobService jobService;

    @Test
    void adminCreatesJobForRequestedCompany() {
        when(companyService.getCompanyById(1L)).thenReturn(company(1L));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Job saved = jobService.createJob(request(1L), adminPrincipal());

        ArgumentCaptor<Job> jobCaptor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(jobCaptor.capture());
        assertEquals("Java Engineer", saved.getTitle());
        assertEquals(1L, jobCaptor.getValue().getCompany().getId());
    }

    @Test
    void companyCanCreateJobWithoutRequestCompanyId() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Job saved = jobService.createJob(request(null), companyPrincipal(4L));

        assertEquals(2L, saved.getCompany().getId());
        verify(companyService, never()).getCompanyById(any());
    }

    @Test
    void companyCreationIgnoresForgedRequestCompanyId() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Job saved = jobService.createJob(request(99L), companyPrincipal(4L));

        assertEquals(2L, saved.getCompany().getId());
        verify(companyService, never()).getCompanyById(any());
    }

    @Test
    void internshipCreationPersistsOnlySuppliedVerifiedDetails() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));
        JobRequest request = new JobRequest(
                "Data Analyst Intern",
                null,
                "Analyze datasets",
                "Remote",
                JobType.INTERNSHIP,
                null,
                "SQL, Python",
                null,
                null,
                LocalDate.now().plusDays(7),
                JobStatus.OPEN,
                OpportunityType.INTERNSHIP,
                WorkMode.REMOTE,
                ExperienceRequirement.FRESHER,
                "3 months",
                new BigDecimal("12000.00"),
                "INR",
                "Students currently pursuing a degree"
        );

        Job saved = jobService.createJob(request, companyPrincipal(4L));

        assertEquals(OpportunityType.INTERNSHIP, saved.getOpportunityType());
        assertEquals(WorkMode.REMOTE, saved.getWorkMode());
        assertEquals(ExperienceRequirement.FRESHER, saved.getExperienceRequirement());
        assertEquals("3 months", saved.getInternshipDuration());
        assertEquals(new BigDecimal("12000.00"), saved.getStipendAmount());
        assertEquals("INR", saved.getStipendCurrency());
        assertEquals("Students currently pursuing a degree", saved.getEligibility());
    }

    @Test
    void adminCreationStillRequiresCompanyId() {
        assertThrows(
                InvalidJobRequestException.class,
                () -> jobService.createJob(request(null), adminPrincipal())
        );
        verify(companyService, never()).getCompanyById(any());
        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void rejectsAdminCreateWhenRequestedCompanyDoesNotExist() {
        when(companyService.getCompanyById(1L)).thenThrow(new CompanyNotFoundException(1L));

        assertThrows(CompanyNotFoundException.class, () -> jobService.createJob(request(1L), adminPrincipal()));
    }

    @Test
    void companySearchIsAlwaysRestrictedToAssignedCompany() {
        Company assignedCompany = company(2L);
        List<Job> ownJobs = List.of(job(2L, assignedCompany));
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(assignedCompany));
        when(jobRepository.searchOpportunities(
                JobStatus.OPEN, 2L, "Java", null, null, null, null, null, null, null))
                .thenReturn(ownJobs);

        assertEquals(
                ownJobs,
                jobService.searchJobs(JobStatus.OPEN, 99L, " Java ", companyPrincipal(4L)));

        verify(jobRepository).searchOpportunities(
                JobStatus.OPEN, 2L, "Java", null, null, null, null, null, null, null);
    }

    @Test
    void adminSearchRetainsCallerCompanyFilter() {
        when(jobRepository.searchOpportunities(
                JobStatus.OPEN, 1L, null, null, null, null, null, null, null, null))
                .thenReturn(List.of());

        jobService.searchJobs(JobStatus.OPEN, 1L, null, adminPrincipal());

        verify(jobRepository).searchOpportunities(
                JobStatus.OPEN, 1L, null, null, null, null, null, null, null, null);
    }

    @Test
    void studentSearchRetainsExistingBehavior() {
        List<Job> jobs = List.of(job(2L, company(1L)));
        when(jobRepository.searchOpportunities(
                null, null, null, null, null, null, null, null, null, null))
                .thenReturn(jobs);

        assertEquals(jobs, jobService.searchJobs(null, null, null, studentPrincipal()));
        verify(companyRepository, never()).findByUser_Id(any());
    }

    @Test
    void companyCannotViewAnotherCompaniesJob() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.findByIdAndCompany_Id(10L, 2L)).thenReturn(Optional.empty());

        assertThrows(
                JobNotFoundException.class,
                () -> jobService.getJobById(10L, companyPrincipal(4L)));

        verify(jobRepository, never()).findById(10L);
    }

    @Test
    void adminCanViewAnyJob() {
        Job job = job(10L, company(1L));
        when(jobRepository.findById(10L)).thenReturn(Optional.of(job));

        assertEquals(job, jobService.getJobById(10L, adminPrincipal()));
    }

    @Test
    void companyCannotUpdateAnotherCompaniesJob() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.findByIdAndCompany_Id(10L, 2L)).thenReturn(Optional.empty());

        assertThrows(
                JobNotFoundException.class,
                () -> jobService.updateJob(10L, request(99L), companyPrincipal(4L)));

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void companyUpdateKeepsJobAssignedToItsOwnCompany() {
        Company assignedCompany = company(2L);
        Job existing = job(10L, assignedCompany);
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(assignedCompany));
        when(jobRepository.findByIdAndCompany_Id(10L, 2L)).thenReturn(Optional.of(existing));
        when(jobRepository.save(existing)).thenReturn(existing);

        Job updated = jobService.updateJob(10L, request(99L), companyPrincipal(4L));

        assertEquals(2L, updated.getCompany().getId());
        verify(companyService, never()).getCompanyById(any());
    }

    @Test
    void companyCannotDeleteAnotherCompaniesJob() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.of(company(2L)));
        when(jobRepository.findByIdAndCompany_Id(10L, 2L)).thenReturn(Optional.empty());

        assertThrows(
                JobNotFoundException.class,
                () -> jobService.deleteJob(10L, companyPrincipal(4L)));

        verify(jobRepository, never()).delete(any(Job.class));
    }

    @Test
    void adminCanUpdateAndDeleteAnyJob() {
        Company requestedCompany = company(1L);
        Job existing = job(10L, company(2L));
        when(jobRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(companyService.getCompanyById(1L)).thenReturn(requestedCompany);
        when(jobRepository.save(existing)).thenReturn(existing);

        Job updated = jobService.updateJob(10L, request(1L), adminPrincipal());

        assertEquals(1L, updated.getCompany().getId());
        jobService.deleteJob(10L, adminPrincipal());
        verify(jobRepository).delete(existing);
    }

    @Test
    void companyWithoutAssignmentIsDeniedForJobOperations() {
        when(companyRepository.findByUser_Id(4L)).thenReturn(Optional.empty());
        JwtPrincipal company = companyPrincipal(4L);

        assertThrows(AccessDeniedException.class,
                () -> jobService.searchJobs(null, null, null, company));
        assertThrows(AccessDeniedException.class, () -> jobService.getJobById(1L, company));
        assertThrows(AccessDeniedException.class, () -> jobService.createJob(request(1L), company));
        assertThrows(AccessDeniedException.class, () -> jobService.updateJob(1L, request(1L), company));
        assertThrows(AccessDeniedException.class, () -> jobService.deleteJob(1L, company));

        verify(jobRepository, never()).findById(any());
        verify(jobRepository, never()).save(any(Job.class));
        verify(jobRepository, never()).delete(any(Job.class));
    }

    private JobRequest request(Long companyId) {
        return new JobRequest(
                "Java Engineer",
                companyId,
                "Build Java services",
                "Remote",
                JobType.FULL_TIME,
                new BigDecimal("7.50"),
                "Java, Spring",
                new BigDecimal("50000.00"),
                new BigDecimal("90000.00"),
                LocalDate.now().plusDays(7),
                JobStatus.OPEN
        );
    }

    private Company company(Long id) {
        Company company = new Company();
        company.setId(id);
        company.setCompanyName("Acme");
        company.setIndustry("Technology");
        return company;
    }

    private Job job(Long id, Company company) {
        Job job = new Job();
        job.setId(id);
        job.setTitle("Java Engineer");
        job.setCompany(company);
        return job;
    }

    private JwtPrincipal companyPrincipal(Long userId) {
        return new JwtPrincipal(userId, "company@example.com", UserRole.COMPANY);
    }

    private JwtPrincipal studentPrincipal() {
        return new JwtPrincipal(3L, "student@example.com", UserRole.STUDENT);
    }

    private JwtPrincipal adminPrincipal() {
        return new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
    }
}
