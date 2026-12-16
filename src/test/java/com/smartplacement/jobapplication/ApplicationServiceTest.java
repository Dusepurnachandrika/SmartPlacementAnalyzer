package com.smartplacement.jobapplication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobNotFoundException;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationStatusHistoryRepository applicationStatusHistoryRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApplicationService applicationService;

    @BeforeEach
    void provideReferencesForAuthenticatedActors() {
        lenient().when(userRepository.getReferenceById(anyLong())).thenAnswer(invocation -> {
            Long userId = invocation.getArgument(0);
            User user = mock(User.class);
            when(user.getId()).thenReturn(userId);
            return user;
        });
    }

    @Test
    void studentAppliesForOpenJobWithServerAssignedPendingStatus() {
        Student student = student(10L, 42L);
        Job job = job(20L, 30L, JobStatus.OPEN);
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(jobRepository.findById(20L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByStudent_IdAndJob_Id(10L, 20L)).thenReturn(false);
        when(applicationRepository.saveAndFlush(any(Application.class))).thenAnswer(invocation -> {
            Application saved = invocation.getArgument(0);
            saved.setId(50L);
            return saved;
        });

        ApplicationResponse response = applicationService.apply(
                studentPrincipal(42L),
                new ApplicationRequest(20L));

        ArgumentCaptor<Application> captor = ArgumentCaptor.forClass(Application.class);
        verify(applicationRepository).saveAndFlush(captor.capture());
        assertEquals(ApplicationStatus.PENDING, captor.getValue().getStatus());
        assertEquals(50L, response.applicationId());
        assertEquals(10L, response.studentId());
        assertEquals(20L, response.jobId());
        assertEquals(30L, response.companyId());
        assertEquals("Acme", response.companyName());
        assertEquals(ApplicationStatus.PENDING, response.status());

        ApplicationStatusHistory history = captureSingleHistory();
        assertEquals(50L, history.getApplication().getId());
        assertNull(history.getFromStatus());
        assertEquals(ApplicationStatus.PENDING, history.getToStatus());
        assertEquals(42L, history.getActor().getId());
    }

    @Test
    void duplicateApplicationIsRejectedBeforeInsert() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(jobRepository.findById(20L)).thenReturn(Optional.of(job(20L, 30L, JobStatus.OPEN)));
        when(applicationRepository.existsByStudent_IdAndJob_Id(10L, 20L)).thenReturn(true);

        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.apply(studentPrincipal(42L), new ApplicationRequest(20L)));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void concurrentDuplicateInsertIsReturnedAsConflict() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(jobRepository.findById(20L)).thenReturn(Optional.of(job(20L, 30L, JobStatus.OPEN)));
        when(applicationRepository.existsByStudent_IdAndJob_Id(10L, 20L)).thenReturn(false);
        ConstraintViolationException duplicate = new ConstraintViolationException(
                "duplicate application",
                null,
                "uk_applications_student_job");
        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate", duplicate));

        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.apply(studentPrincipal(42L), new ApplicationRequest(20L)));
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void applicationToClosedJobIsRejected() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(jobRepository.findById(20L)).thenReturn(Optional.of(job(20L, 30L, JobStatus.CLOSED)));

        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.apply(studentPrincipal(42L), new ApplicationRequest(20L)));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void studentWithoutLinkedProfileCannotApply() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of());

        assertThrows(
                ApplicationProfileNotFoundException.class,
                () -> applicationService.apply(studentPrincipal(42L), new ApplicationRequest(20L)));

        verify(jobRepository, never()).findById(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void missingJobIsNotFound() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(jobRepository.findById(20L)).thenReturn(Optional.empty());

        assertThrows(
                JobNotFoundException.class,
                () -> applicationService.apply(studentPrincipal(42L), new ApplicationRequest(20L)));
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void studentListIsScopedToLinkedProfile() {
        Student student = student(10L, 42L);
        List<Application> applications = List.of(application(50L, student, job(20L, 30L, JobStatus.OPEN)));
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByStudent_Id(10L)).thenReturn(applications);

        assertEquals(50L, applicationService.getAll(studentPrincipal(42L)).getFirst().applicationId());

        verify(applicationRepository).findByStudent_Id(10L);
        verify(applicationRepository, never()).findAll();
    }

    @Test
    void studentCannotAccessAnotherStudentsApplication() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.empty());

        assertThrows(
                ApplicationNotFoundException.class,
                () -> applicationService.getById(50L, studentPrincipal(42L)));
    }

    @Test
    void studentCanUpdateOwnApplicationTrackerStatus() {
        Student student = student(10L, 42L);
        Application application = application(50L, student, job(20L, 30L, JobStatus.OPEN));
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(application)).thenReturn(application);

        ApplicationResponse response = applicationService.updateStatus(
                50L,
                new ApplicationStatusRequest(ApplicationStatus.ASSESSMENT),
                studentPrincipal(42L));

        assertEquals(ApplicationStatus.ASSESSMENT, response.status());
        verify(applicationRepository).saveAndFlush(application);
        assertHistory(ApplicationStatus.PENDING, ApplicationStatus.ASSESSMENT, 42L);
    }

    @Test
    void studentCanWithdrawOwnPendingApplication() {
        Student student = student(10L, 42L);
        Application application = application(50L, student, job(20L, 30L, JobStatus.OPEN));
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(application)).thenReturn(application);

        ApplicationResponse response = applicationService.withdraw(50L, studentPrincipal(42L));

        assertEquals(ApplicationStatus.WITHDRAWN, response.status());
        ApplicationStatusHistory history = captureSingleHistory();
        assertEquals(50L, history.getApplication().getId());
        assertEquals(ApplicationStatus.PENDING, history.getFromStatus());
        assertEquals(ApplicationStatus.WITHDRAWN, history.getToStatus());
        assertEquals(42L, history.getActor().getId());
    }

    @Test
    void studentCanTrackExternalApplicationWithCanonicalUrlAndMetadata() {
        Student student = student(10L, 42L);
        LocalDate appliedDate = LocalDate.of(2026, 12, 1);
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.existsByStudent_IdAndExternalUrlHash(anyLong(), any()))
                .thenReturn(false);
        when(applicationRepository.saveAndFlush(any(Application.class))).thenAnswer(invocation -> {
            Application saved = invocation.getArgument(0);
            saved.setId(88L);
            return saved;
        });

        ApplicationResponse response = applicationService.trackExternal(
                studentPrincipal(42L),
                new ExternalApplicationRequest(
                        "  Example Labs ",
                        "  Platform Intern ",
                        ApplicationSource.LINKEDIN,
                        "https://LinkedIn.com/jobs/view/123/",
                        appliedDate,
                        "Follow up with recruiter",
                        LocalDate.of(2026, 12, 10)
                ));

        assertEquals(88L, response.applicationId());
        assertEquals("Example Labs", response.companyName());
        assertEquals("Platform Intern", response.jobTitle());
        assertEquals(ApplicationSource.LINKEDIN, response.source());
        assertEquals("https://linkedin.com/jobs/view/123/", response.applicationUrl());
        assertEquals(ApplicationStatus.APPLIED, response.status());
        assertEquals(appliedDate.atTime(12, 0), response.appliedAt());
        assertEquals(LocalDate.of(2026, 12, 10), response.followUpDate());
        assertEquals("Follow up with recruiter", response.notes());
        assertNull(response.jobId());
        ArgumentCaptor<Application> captor = ArgumentCaptor.forClass(Application.class);
        verify(applicationRepository).saveAndFlush(captor.capture());
        assertEquals(64, captor.getValue().getExternalUrlHash().length());
        assertEquals(ApplicationSource.LINKEDIN, captor.getValue().getSource());
        ApplicationStatusHistory history = captureSingleHistory();
        assertEquals(ApplicationStatus.APPLIED, history.getToStatus());
        assertEquals(42L, history.getActor().getId());
    }

    @Test
    void duplicateExternalApplicationIsRejectedBeforeInsert() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(applicationRepository.existsByStudent_IdAndExternalUrlHash(anyLong(), any()))
                .thenReturn(true);

        assertThrows(ApplicationConflictException.class, () -> applicationService.trackExternal(
                studentPrincipal(42L),
                externalRequest("https://jobs.example/jobs/1")));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void externalApplicationRejectsInternalSourceAndCredentialBearingUrls() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));

        assertThrows(InvalidApplicationRequestException.class, () -> applicationService.trackExternal(
                studentPrincipal(42L),
                new ExternalApplicationRequest(
                        "Example", "Engineer", ApplicationSource.INTERNAL,
                        "https://jobs.example/jobs/1", null, null, null)));
        assertThrows(InvalidApplicationRequestException.class, () -> applicationService.trackExternal(
                studentPrincipal(42L),
                externalRequest("https://user:password@jobs.example/jobs/1")));

        verify(applicationRepository, never()).saveAndFlush(any());
    }

    @Test
    void studentCanUpdateOwnTrackerStatusAndCannotUpdateAnotherStudentsDetails() {
        Student student = student(10L, 42L);
        Application application = application(50L, student, job(20L, 30L, JobStatus.OPEN));
        application.setSource(ApplicationSource.INTERNAL);
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(application)).thenReturn(application);

        ApplicationResponse updated = applicationService.updateStatus(
                50L,
                new ApplicationStatusRequest(ApplicationStatus.INTERVIEW),
                studentPrincipal(42L));

        assertEquals(ApplicationStatus.INTERVIEW, updated.status());
        assertHistory(ApplicationStatus.PENDING, ApplicationStatus.INTERVIEW, 42L);

        when(applicationRepository.findByIdAndStudent_Id(51L, 10L)).thenReturn(Optional.empty());
        assertThrows(ApplicationNotFoundException.class, () -> applicationService.updateDetails(
                51L,
                new ApplicationDetailsRequest("private note", LocalDate.now().plusDays(1)),
                studentPrincipal(42L)));
    }

    @Test
    void studentCannotSetUnsupportedLegacyTrackerStatuses() {
        Student student = student(10L, 42L);
        Application application = application(50L, student, job(20L, 30L, JobStatus.OPEN));
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.of(application));

        assertThrows(ApplicationConflictException.class, () -> applicationService.updateStatus(
                50L,
                new ApplicationStatusRequest(ApplicationStatus.PENDING),
                studentPrincipal(42L)));
        verify(applicationRepository, never()).saveAndFlush(any());
    }

    private ExternalApplicationRequest externalRequest(String applicationUrl) {
        return new ExternalApplicationRequest(
                "Example", "Engineer", ApplicationSource.INDEED, applicationUrl,
                LocalDate.now(), null, null);
    }

    @Test
    void studentCannotWithdrawAnotherStudentsApplication() {
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student(10L, 42L)));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.empty());

        assertThrows(
                ApplicationNotFoundException.class,
                () -> applicationService.withdraw(50L, studentPrincipal(42L)));
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void studentCannotWithdrawNonPendingApplication() {
        Student student = student(10L, 42L);
        Application application = application(50L, student, job(20L, 30L, JobStatus.OPEN));
        application.setStatus(ApplicationStatus.SHORTLISTED);
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(student));
        when(applicationRepository.findByIdAndStudent_Id(50L, 10L)).thenReturn(Optional.of(application));

        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.withdraw(50L, studentPrincipal(42L)));

        verify(applicationRepository, never()).saveAndFlush(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void adminCanListAndReviewAllApplications() {
        Application application = application(50L, student(10L, 42L), job(20L, 30L, JobStatus.OPEN));
        when(applicationRepository.findAll()).thenReturn(List.of(application));
        when(applicationRepository.findById(50L)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(application)).thenReturn(application);

        assertEquals(1, applicationService.getAll(adminPrincipal()).size());
        ApplicationResponse response = applicationService.updateStatus(
                50L,
                new ApplicationStatusRequest(ApplicationStatus.REJECTED),
                adminPrincipal());

        assertEquals(ApplicationStatus.REJECTED, response.status());
        assertHistory(ApplicationStatus.PENDING, ApplicationStatus.REJECTED, 99L);
    }

    @Test
    void companyCanReadAndReviewOnlyItsApplications() {
        Application application = application(50L, student(10L, 42L), job(20L, 30L, JobStatus.OPEN));
        Company company = company(30L);
        when(companyRepository.findByUser_Id(70L)).thenReturn(Optional.of(company));
        when(applicationRepository.findByJob_Company_Id(30L)).thenReturn(List.of(application));
        when(applicationRepository.findByIdAndJob_Company_Id(50L, 30L)).thenReturn(Optional.of(application));
        when(applicationRepository.saveAndFlush(application)).thenReturn(application);

        assertEquals(1, applicationService.getAll(companyPrincipal(70L)).size());
        ApplicationResponse response = applicationService.updateStatus(
                50L,
                new ApplicationStatusRequest(ApplicationStatus.SHORTLISTED),
                companyPrincipal(70L));

        assertEquals(ApplicationStatus.SHORTLISTED, response.status());
        assertHistory(ApplicationStatus.PENDING, ApplicationStatus.SHORTLISTED, 70L);
        verify(applicationRepository).findByJob_Company_Id(30L);
    }

    @Test
    void companyWithoutAssignmentIsDenied() {
        when(companyRepository.findByUser_Id(70L)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> applicationService.getAll(companyPrincipal(70L)));

        verify(applicationRepository, never()).findByJob_Company_Id(any());
    }

    @Test
    void companyCannotAccessAnotherCompaniesApplication() {
        when(companyRepository.findByUser_Id(70L)).thenReturn(Optional.of(company(30L)));
        when(applicationRepository.findByIdAndJob_Company_Id(50L, 30L)).thenReturn(Optional.empty());

        assertThrows(
                ApplicationNotFoundException.class,
                () -> applicationService.getById(50L, companyPrincipal(70L)));
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void invalidReviewStatusAndTransitionAreRejected() {
        Application application = application(50L, student(10L, 42L), job(20L, 30L, JobStatus.OPEN));
        when(applicationRepository.findById(50L)).thenReturn(Optional.of(application));
        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.updateStatus(
                        50L,
                        new ApplicationStatusRequest(ApplicationStatus.WITHDRAWN),
                        adminPrincipal()));

        application.setStatus(ApplicationStatus.WITHDRAWN);

        assertThrows(
                ApplicationConflictException.class,
                () -> applicationService.updateStatus(
                        50L,
                        new ApplicationStatusRequest(ApplicationStatus.REJECTED),
                        adminPrincipal()));
        verify(applicationRepository, never()).saveAndFlush(any());
        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    @Test
    void companyCannotRecordHistoryForAnotherCompaniesApplication() {
        when(companyRepository.findByUser_Id(70L)).thenReturn(Optional.of(company(30L)));
        when(applicationRepository.findByIdAndJob_Company_Id(50L, 30L)).thenReturn(Optional.empty());

        assertThrows(
                ApplicationNotFoundException.class,
                () -> applicationService.updateStatus(
                        50L,
                        new ApplicationStatusRequest(ApplicationStatus.SHORTLISTED),
                        companyPrincipal(70L)));

        verify(applicationStatusHistoryRepository, never()).save(any());
    }

    private ApplicationStatusHistory captureSingleHistory() {
        ArgumentCaptor<ApplicationStatusHistory> captor = ArgumentCaptor.forClass(ApplicationStatusHistory.class);
        verify(applicationStatusHistoryRepository).save(captor.capture());
        return captor.getValue();
    }

    private void assertHistory(ApplicationStatus fromStatus, ApplicationStatus toStatus, Long actorUserId) {
        ApplicationStatusHistory history = captureSingleHistory();
        assertEquals(50L, history.getApplication().getId());
        assertEquals(fromStatus, history.getFromStatus());
        assertEquals(toStatus, history.getToStatus());
        assertEquals(actorUserId, history.getActor().getId());
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }

    private JwtPrincipal companyPrincipal(Long userId) {
        return new JwtPrincipal(userId, "company@example.com", UserRole.COMPANY);
    }

    private JwtPrincipal adminPrincipal() {
        return new JwtPrincipal(99L, "admin@example.com", UserRole.ADMIN);
    }

    private Student student(Long id, Long userId) {
        Student student = new Student();
        student.setId(id);
        student.setFullName("Test Student");
        student.setEmail("student-" + userId + "@example.com");
        return student;
    }

    private Company company(Long id) {
        Company company = new Company();
        company.setId(id);
        company.setCompanyName("Acme");
        company.setIndustry("Technology");
        return company;
    }

    private Job job(Long id, Long companyId, JobStatus status) {
        Job job = new Job();
        job.setId(id);
        job.setTitle("Java Engineer");
        job.setCompany(company(companyId));
        job.setJobType(JobType.FULL_TIME);
        job.setApplicationDeadline(LocalDate.now().plusDays(7));
        job.setStatus(status);
        return job;
    }

    private Application application(Long id, Student student, Job job) {
        Application application = new Application();
        application.setId(id);
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);
        return application;
    }
}
