package com.smartplacement.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyCategory;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.data.domain.PageRequest;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:job-repository-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
class JobRepositoryTest {

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private jakarta.persistence.EntityManagerFactory entityManagerFactory;

    private Company company;
    private Company otherCompany;

    @BeforeEach
    void setUp() {
        company = persistCompany("Acme");
        otherCompany = persistCompany("Globex");

        jobRepository.saveAll(List.of(
                job("Java Engineer", "Remote", company, JobStatus.OPEN),
                job("Data Analyst", "New York", company, JobStatus.CLOSED),
                job("Product Designer", "Remote", otherCompany, JobStatus.OPEN)
        ));
        jobRepository.flush();
    }

    @Test
    void derivedQueriesFilterStatusCompanyAndTitleOrLocation() {
        assertEquals(2, jobRepository.findByStatus(JobStatus.OPEN).size());
        assertEquals(2, jobRepository.findByCompany_Id(company.getId()).size());
        assertEquals(
                2,
                jobRepository.findByTitleContainingIgnoreCaseOrLocationContainingIgnoreCase(
                        "java", "remote").size());
        assertEquals(2, jobRepository.findOpenJobs().size());
    }

    @Test
    void searchJobsCombinesOptionalFiltersAndMatchesKeywordCaseInsensitively() {
        assertEquals(
                List.of("Java Engineer"),
                jobRepository.searchJobs(JobStatus.OPEN, company.getId(), "JAVA")
                        .stream()
                        .map(Job::getTitle)
                        .toList());
        assertEquals(
                List.of("Data Analyst"),
                jobRepository.searchJobs(JobStatus.CLOSED, null, null)
                        .stream()
                        .map(Job::getTitle)
                        .toList());
        assertEquals(2, jobRepository.searchJobs(null, null, "remote").size());
    }

    @Test
    void searchJobsFetchesCompanyWithoutPerResultQueriesAndSupportsBoundedPages() {
        entityManager.clear();
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        List<Job> jobs = jobRepository.searchJobs(null, null, null);
        List<String> companyNames = jobs.stream()
                .map(job -> job.getCompany().getCompanyName())
                .toList();

        assertEquals(3, companyNames.size());
        assertEquals(1, statistics.getPrepareStatementCount());

        var page = jobRepository.searchJobs(null, company.getId(), null, PageRequest.of(0, 1));
        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertTrue(entityManager.getEntityManagerFactory()
                .getPersistenceUnitUtil()
                .isLoaded(page.getContent().getFirst(), "company"));
    }

    @Test
    void lookupByIdAndCompanyIdDoesNotReturnAnotherCompaniesJob() {
        Job companyJob = jobRepository.findByCompany_Id(company.getId()).getFirst();

        assertTrue(jobRepository.findByIdAndCompany_Id(companyJob.getId(), company.getId()).isPresent());
        assertTrue(jobRepository.findByIdAndCompany_Id(companyJob.getId(), otherCompany.getId()).isEmpty());
    }

    @Test
    void countsJobTypesAcrossOpenAndClosedJobs() {
        Job closedInternship = job("Past Internship", "Remote", company, JobStatus.CLOSED);
        closedInternship.setJobType(JobType.INTERNSHIP);
        jobRepository.saveAndFlush(closedInternship);

        assertEquals(1, jobRepository.countByJobType(JobType.INTERNSHIP));
        assertEquals(3, jobRepository.countByJobType(JobType.FULL_TIME));
    }

    @Test
    void discoveryFiltersOpportunityCategoryWorkModeExperienceRoleSkillsAndLocation() {
        company.setCompanyCategory(CompanyCategory.PRODUCT_BASED);
        Job javaJob = jobRepository.findByCompany_Id(company.getId()).stream()
                .filter(job -> job.getTitle().equals("Java Engineer"))
                .findFirst()
                .orElseThrow();
        javaJob.setWorkMode(WorkMode.REMOTE);
        javaJob.setExperienceRequirement(ExperienceRequirement.FRESHER);
        javaJob.setOpportunityType(OpportunityType.JOB);
        javaJob.setRequiredSkills("Java, Spring Boot");

        otherCompany.setCompanyCategory(CompanyCategory.SERVICE_BASED);
        Job internship = jobRepository.findByCompany_Id(otherCompany.getId()).getFirst();
        internship.setOpportunityType(OpportunityType.INTERNSHIP);
        internship.setWorkMode(WorkMode.HYBRID);
        internship.setRequiredSkills("Figma, UX");

        assertEquals(
                List.of("Java Engineer"),
                jobRepository.searchOpportunities(
                                JobStatus.OPEN, null, null, OpportunityType.JOB, CompanyCategory.PRODUCT_BASED,
                                WorkMode.REMOTE, ExperienceRequirement.FRESHER, "Java", "Spring Boot", "Remote")
                        .stream()
                        .map(Job::getTitle)
                        .toList());
        assertEquals(
                List.of("Product Designer"),
                jobRepository.searchOpportunities(
                                JobStatus.OPEN, null, null, OpportunityType.INTERNSHIP, CompanyCategory.SERVICE_BASED,
                                WorkMode.HYBRID, null, "Product", "UX", null)
                        .stream()
                        .map(Job::getTitle)
                        .toList());
    }

    @Test
    void fresherEntryLevelExperiencedAndInternshipFiltersRemainDistinct() {
        Job fresherJob = job("Java Developer Fresher", "Bengaluru", company, JobStatus.OPEN);
        fresherJob.setExperienceRequirement(ExperienceRequirement.FRESHER);
        Job entryLevelJob = job("Java Developer Entry Level", "Bengaluru", company, JobStatus.OPEN);
        entryLevelJob.setExperienceRequirement(ExperienceRequirement.ENTRY_LEVEL);
        Job experiencedJob = job("Senior Java Developer", "Bengaluru", company, JobStatus.OPEN);
        experiencedJob.setExperienceRequirement(ExperienceRequirement.EXPERIENCED);
        Job internship = job("Java Developer Intern", "Bengaluru", company, JobStatus.OPEN);
        internship.setOpportunityType(OpportunityType.INTERNSHIP);
        internship.setExperienceRequirement(ExperienceRequirement.FRESHER);
        jobRepository.saveAllAndFlush(List.of(fresherJob, entryLevelJob, experiencedJob, internship));

        assertEquals(
                List.of("Java Developer Fresher"),
                findJavaJobs(ExperienceRequirement.FRESHER, OpportunityType.JOB));
        assertEquals(
                List.of("Java Developer Entry Level"),
                findJavaJobs(ExperienceRequirement.ENTRY_LEVEL, OpportunityType.JOB));
        assertEquals(
                List.of("Senior Java Developer"),
                findJavaJobs(ExperienceRequirement.EXPERIENCED, OpportunityType.JOB));
        assertEquals(
                List.of("Java Developer Intern"),
                findJavaJobs(null, OpportunityType.INTERNSHIP));
    }

    @Test
    void loadsOpenJobsWithCompaniesAndExcludesClosedJobs() {
        List<Job> openJobs = jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN);

        assertEquals(2, openJobs.size());
        assertTrue(openJobs.get(0).getId() < openJobs.get(1).getId());
        assertTrue(entityManager.getEntityManagerFactory()
                .getPersistenceUnitUtil()
                .isLoaded(openJobs.getFirst(), "company"));
    }

    private Company persistCompany(String name) {
        Company saved = new Company();
        saved.setCompanyName(name);
        saved.setIndustry("Technology");
        entityManager.persist(saved);
        entityManager.flush();
        return saved;
    }

    private Job job(String title, String location, Company jobCompany, JobStatus status) {
        Job job = new Job();
        job.setTitle(title);
        job.setCompany(jobCompany);
        job.setDescription("Role description");
        job.setLocation(location);
        job.setJobType(JobType.FULL_TIME);
        job.setApplicationDeadline(LocalDate.now().plusDays(7));
        job.setStatus(status);
        return job;
    }

    private List<String> findJavaJobs(
            ExperienceRequirement experienceRequirement,
            OpportunityType opportunityType) {
        return jobRepository.searchOpportunities(
                        JobStatus.OPEN,
                        null,
                        null,
                        opportunityType,
                        null,
                        null,
                        experienceRequirement,
                        "Java Developer",
                        null,
                        null)
                .stream()
                .map(Job::getTitle)
                .toList();
    }
}
