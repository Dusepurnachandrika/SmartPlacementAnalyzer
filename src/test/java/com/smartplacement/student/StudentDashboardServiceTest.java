package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobSkillMatchService;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.jobapplication.Application;
import com.smartplacement.jobapplication.ApplicationRepository;
import com.smartplacement.jobapplication.ApplicationStatus;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class StudentDashboardServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private JobRepository jobRepository;

    private StudentDashboardService dashboardService;

    @BeforeEach
    void setUp() {
        JobSkillMatchService matchService = new JobSkillMatchService(jobRepository, studentRepository);
        dashboardService = new StudentDashboardService(
                studentRepository,
                applicationRepository,
                jobRepository,
                matchService
        );
    }

    @Test
    void buildsDashboardWithProfileCountsMatchesAndUnappliedMissingSkills() {
        Student student = student(5L, "Asha", "Computer Science", 2026, "8.75",
                "Java", "Spring Boot", "SQL", "Docker", "Python");
        Job pendingJob = job(101L, "Backend Intern", "Java, Spring Boot", JobType.INTERNSHIP,
                JobStatus.OPEN, "Acme");
        Job shortlistedJob = job(102L, "Backend Engineer",
                "Java, Spring Boot, SQL, Docker, AWS", JobType.FULL_TIME, JobStatus.OPEN, "Globex");
        Job rejectedJob = job(103L, "Cloud Engineer",
                "Java, Go, Rust, Kubernetes, TypeScript", JobType.PART_TIME, JobStatus.CLOSED, "Acme");
        Job withdrawnJob = job(104L, "Frontend Engineer", "JavaScript",
                JobType.PART_TIME, JobStatus.OPEN, "Globex");
        Job firstUnappliedJob = job(105L, "Platform Intern", "Rust, RUST, Rust",
                JobType.INTERNSHIP, JobStatus.OPEN, "Acme");
        Job secondUnappliedJob = job(106L, "Cloud Developer", "RUST, React",
                JobType.PART_TIME, JobStatus.OPEN, "Globex");
        Job thirdUnappliedJob = job(107L, "UI Engineer", "Angular",
                JobType.FULL_TIME, JobStatus.OPEN, "Acme");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_Id(5L)).thenReturn(List.of(
                application(student, pendingJob, ApplicationStatus.PENDING),
                application(student, shortlistedJob, ApplicationStatus.SHORTLISTED),
                application(student, rejectedJob, ApplicationStatus.REJECTED),
                application(student, withdrawnJob, ApplicationStatus.WITHDRAWN)
        ));
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of(
                pendingJob,
                shortlistedJob,
                withdrawnJob,
                firstUnappliedJob,
                secondUnappliedJob,
                thirdUnappliedJob
        ));
        when(jobRepository.countByJobType(JobType.INTERNSHIP)).thenReturn(3L);
        when(jobRepository.countByJobType(JobType.FULL_TIME)).thenReturn(2L);

        StudentDashboardResponse result = dashboardService.getDashboard(studentPrincipal(42L));

        assertEquals("Asha", result.studentName());
        assertEquals("Computer Science", result.branch());
        assertEquals(2026, result.graduationYear());
        assertEquals(new BigDecimal("8.75"), result.cgpa());
        assertEquals(5, result.totalSkills());
        assertEquals(6, result.totalOpenJobs());
        assertEquals(3, result.totalInternships());
        assertEquals(2, result.totalFullTimeJobs());
        assertEquals(4, result.totalApplications());
        assertEquals(1, result.pendingApplications());
        assertEquals(1, result.shortlistedApplications());
        assertEquals(1, result.rejectedApplications());
        assertEquals(1, result.withdrawnApplications());
        assertEquals(new BigDecimal("66.67"), result.averageMatchPercentage());
        assertEquals(List.of(101L, 102L), result.highMatchJobs().stream()
                .map(DashboardJobMatch::jobId)
                .toList());
        assertEquals(List.of(103L, 104L), result.lowMatchJobs().stream()
                .map(DashboardJobMatch::jobId)
                .toList());
        assertEquals("Acme", result.highMatchJobs().getFirst().companyName());
        assertEquals(List.of(
                new MissingSkillSummary("Angular", 1),
                new MissingSkillSummary("React", 1),
                new MissingSkillSummary("Rust", 2)
        ), result.missingSkills());
        assertEquals(PlacementReadiness.DEVELOPING, result.placementReadiness());

        verify(studentRepository).findOneByUser_Id(42L);
        verify(applicationRepository).findByStudent_Id(5L);
    }

    @Test
    void reportsZeroesWhenThereAreNoApplicationsOrOpenJobs() {
        Student student = student(6L, "Mina", "IT", 2025, null);
        when(studentRepository.findOneByUser_Id(43L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_Id(6L)).thenReturn(List.of());
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of());

        StudentDashboardResponse result = dashboardService.getDashboard(studentPrincipal(43L));

        assertEquals(0, result.totalSkills());
        assertEquals(0, result.totalApplications());
        assertEquals(0, result.totalOpenJobs());
        assertEquals(0, result.totalInternships());
        assertEquals(0, result.totalFullTimeJobs());
        assertEquals(BigDecimal.ZERO.setScale(2), result.averageMatchPercentage());
        assertEquals(List.of(), result.missingSkills());
        assertEquals(PlacementReadiness.NEEDS_IMPROVEMENT, result.placementReadiness());
    }

    @Test
    void noSavedSkillsProducesZeroMatchForAnApplication() {
        Student student = student(7L, "No Skills", "CS", 2026, "7.00");
        Job appliedJob = job(201L, "Backend Engineer", "Java, Spring", JobType.FULL_TIME,
                JobStatus.CLOSED, "Acme");
        when(studentRepository.findOneByUser_Id(44L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_Id(7L))
                .thenReturn(List.of(application(student, appliedJob, ApplicationStatus.PENDING)));
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of());

        StudentDashboardResponse result = dashboardService.getDashboard(studentPrincipal(44L));

        assertEquals(0, result.totalSkills());
        assertEquals(BigDecimal.ZERO.setScale(2), result.averageMatchPercentage());
        assertEquals(List.of("Java", "Spring"), result.lowMatchJobs().getFirst().missingSkills());
    }

    @Test
    void jobsWithEmptyRequiredSkillsHaveZeroMatchWithoutAZeroDivision() {
        Student student = student(8L, "Asha", "CS", 2026, "8.00", "Java");
        Job appliedJob = job(202L, "General Role", " , ", JobType.FULL_TIME,
                JobStatus.CLOSED, "Acme");
        when(studentRepository.findOneByUser_Id(45L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_Id(8L))
                .thenReturn(List.of(application(student, appliedJob, ApplicationStatus.PENDING)));
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of());

        StudentDashboardResponse result = dashboardService.getDashboard(studentPrincipal(45L));

        assertEquals(BigDecimal.ZERO.setScale(2), result.averageMatchPercentage());
        assertEquals(0, result.highMatchJobs().size());
        assertEquals(1, result.lowMatchJobs().size());
        assertEquals(List.of(), result.lowMatchJobs().getFirst().matchedSkills());
        assertEquals(List.of(), result.lowMatchJobs().getFirst().missingSkills());
    }

    @Test
    void readinessUsesTheDocumentedThresholds() {
        Student readyStudent = student(9L, "Ready", "CS", 2026, "9.00",
                "Java", "Spring", "SQL", "Docker", "Python");
        Job eightyPercentJob = job(203L, "Ready Role", "Java, Spring, SQL, Docker, AWS",
                JobType.FULL_TIME, JobStatus.CLOSED, "Acme");
        when(studentRepository.findOneByUser_Id(46L)).thenReturn(Optional.of(readyStudent));
        when(applicationRepository.findByStudent_Id(9L))
                .thenReturn(List.of(application(readyStudent, eightyPercentJob, ApplicationStatus.PENDING)));
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of());

        StudentDashboardResponse result = dashboardService.getDashboard(studentPrincipal(46L));

        assertEquals(new BigDecimal("80.00"), result.averageMatchPercentage());
        assertEquals(PlacementReadiness.READY, result.placementReadiness());
    }

    @Test
    void profileWithoutLinkedStudentReturnsTheExistingNotFoundError() {
        when(studentRepository.findOneByUser_Id(47L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> dashboardService.getDashboard(studentPrincipal(47L))
        );

        verify(applicationRepository, never()).findByStudent_Id(org.mockito.ArgumentMatchers.anyLong());
        verify(jobRepository, never()).findByStatus(JobStatus.OPEN);
    }

    @Test
    void nonStudentPrincipalsCannotLoadDashboardData() {
        JwtPrincipal admin = new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
        JwtPrincipal company = new JwtPrincipal(2L, "company@example.com", UserRole.COMPANY);

        assertThrows(AccessDeniedException.class, () -> dashboardService.getDashboard(admin));
        assertThrows(AccessDeniedException.class, () -> dashboardService.getDashboard(company));

        verify(studentRepository, never()).findOneByUser_Id(org.mockito.ArgumentMatchers.anyLong());
        verify(applicationRepository, never()).findByStudent_Id(org.mockito.ArgumentMatchers.anyLong());
        verify(jobRepository, never()).findByStatus(JobStatus.OPEN);
    }

    @Test
    void dashboardUsesAuthenticatedUserToResolveItsStudentProfile() {
        Student student = student(10L, "Owner", "CS", 2026, null);
        when(studentRepository.findOneByUser_Id(48L)).thenReturn(Optional.of(student));
        when(applicationRepository.findByStudent_Id(10L)).thenReturn(List.of());
        when(jobRepository.findByStatus(JobStatus.OPEN)).thenReturn(List.of());

        dashboardService.getDashboard(studentPrincipal(48L));

        verify(studentRepository).findOneByUser_Id(48L);
        verify(applicationRepository).findByStudent_Id(10L);
    }

    private Student student(
            Long id,
            String name,
            String branch,
            Integer graduationYear,
            String cgpa,
            String... skills) {
        Student student = new Student();
        student.setId(id);
        student.setFullName(name);
        student.setBranch(branch);
        student.setGraduationYear(graduationYear);
        if (cgpa != null) {
            student.setCgpa(new BigDecimal(cgpa));
        }
        for (String skill : skills) {
            student.getSkills().add(new Skill(skill));
        }
        return student;
    }

    private Job job(
            Long id,
            String title,
            String requiredSkills,
            JobType type,
            JobStatus status,
            String companyName) {
        Company company = new Company();
        company.setCompanyName(companyName);
        Job job = new Job();
        job.setId(id);
        job.setTitle(title);
        job.setRequiredSkills(requiredSkills);
        job.setJobType(type);
        job.setStatus(status);
        job.setCompany(company);
        return job;
    }

    private Application application(Student student, Job job, ApplicationStatus status) {
        Application application = new Application();
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(status);
        return application;
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }
}
