package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.job.Job;
import com.smartplacement.jobapplication.Application;
import com.smartplacement.jobapplication.ApplicationAnalyticsRow;
import com.smartplacement.jobapplication.ApplicationRepository;
import com.smartplacement.jobapplication.ApplicationStatus;
import com.smartplacement.jobapplication.ApplicationStatusHistory;
import com.smartplacement.jobapplication.ApplicationStatusHistoryRepository;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class StudentPlacementAnalyticsServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationStatusHistoryRepository applicationStatusHistoryRepository;

    @Mock
    private StudentLearningProgressHistoryRepository progressHistoryRepository;

    @Mock
    private StudentLearningRoadmapService learningRoadmapService;

    private StudentPlacementAnalyticsService analyticsService;
    private final JwtPrincipal studentPrincipal =
            new JwtPrincipal(42L, "student@example.com", UserRole.STUDENT);
    private final Student student = student(101L);

    @BeforeEach
    void setUp() {
        analyticsService = new StudentPlacementAnalyticsService(
                studentRepository,
                applicationRepository,
                applicationStatusHistoryRepository,
                progressHistoryRepository,
                learningRoadmapService
        );
        lenient().when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
    }

    @Test
    void calculatesCurrentStatusCountsWeeklySubmissionsAndShortlistingRate() {
        when(applicationRepository.findAnalyticsRows(
                101L,
                LocalDate.of(2026, 3, 1).atStartOfDay(),
                LocalDate.of(2026, 4, 1).atStartOfDay()
        )).thenReturn(List.of(
                row("2026-03-01T00:00:00", ApplicationStatus.PENDING, 2),
                row("2026-03-08T12:00:00", ApplicationStatus.SHORTLISTED),
                row("2026-03-31T23:59:59", ApplicationStatus.REJECTED),
                row("2026-03-15T10:00:00", ApplicationStatus.WITHDRAWN)
        ));
        when(learningRoadmapService.getRoadmap(studentPrincipal))
                .thenReturn(roadmap(4, 1, 1, 2, "25.00"));

        StudentPlacementAnalyticsResponse response = analyticsService.getAnalytics(
                studentPrincipal,
                "2026-03-01",
                "2026-03-31",
                "WEEK"
        );

        assertEquals("Asha", response.studentName());
        assertEquals(LocalDate.of(2026, 3, 1), response.from());
        assertEquals(LocalDate.of(2026, 3, 31), response.to());
        assertEquals(true, response.dateBoundariesInclusive());
        assertEquals(AnalyticsInterval.WEEK, response.interval());
        assertEquals(5, response.totalApplications());
        assertEquals(2, response.pendingApplications());
        assertEquals(1, response.shortlistedApplications());
        assertEquals(1, response.rejectedApplications());
        assertEquals(1, response.withdrawnApplications());
        assertEquals(2, response.shortlistingRateDenominator());
        assertEquals(new BigDecimal("50.00"), response.shortlistingRate());
        assertEquals(List.of(
                new ApplicationSubmissionTrend(LocalDate.of(2026, 2, 23), 2),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 2), 1),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 9), 1),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 30), 1)
        ), response.submissionTrends());
        assertEquals(4, response.learningProgress().totalRecommendedSkills());
        assertEquals(1, response.learningProgress().completedSkills());
        assertEquals(new BigDecimal("25.00"), response.learningProgress().completionPercentage());
        assertEquals(false, response.historyCoverage().legacyApplicationStatusTransitionsAvailable());
        assertEquals(false, response.historyCoverage().legacyLearningProgressTransitionsAvailable());
    }

    @Test
    void defaultsToMonthlyAndReturnsZeroRateAndEmptyTrendsForNoApplications() {
        when(applicationRepository.findAnalyticsRows(101L, null, null)).thenReturn(List.of());
        when(learningRoadmapService.getRoadmap(studentPrincipal))
                .thenReturn(roadmap(0, 0, 0, 0, "0.00"));

        StudentPlacementAnalyticsResponse response =
                analyticsService.getAnalytics(studentPrincipal, null, null, null);

        assertEquals(AnalyticsInterval.MONTH, response.interval());
        assertEquals(0, response.totalApplications());
        assertEquals(0, response.shortlistingRateDenominator());
        assertEquals(new BigDecimal("0.00"), response.shortlistingRate());
        assertEquals(List.of(), response.submissionTrends());
        assertEquals(0, response.learningProgress().totalRecommendedSkills());
    }

    @Test
    void groupsSubmissionsByDayAndMonthWhenThoseIntervalsAreSelected() {
        List<ApplicationAnalyticsRow> rows = List.of(
                row("2026-03-01T10:00:00", ApplicationStatus.PENDING),
                row("2026-03-02T10:00:00", ApplicationStatus.PENDING),
                row("2026-04-01T10:00:00", ApplicationStatus.PENDING)
        );
        when(applicationRepository.findAnalyticsRows(101L, null, null)).thenReturn(rows);
        when(learningRoadmapService.getRoadmap(studentPrincipal))
                .thenReturn(roadmap(0, 0, 0, 0, "0.00"));

        StudentPlacementAnalyticsResponse daily =
                analyticsService.getAnalytics(studentPrincipal, null, null, "DAY");
        StudentPlacementAnalyticsResponse monthly =
                analyticsService.getAnalytics(studentPrincipal, null, null, "MONTH");

        assertEquals(List.of(
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 1), 1),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 2), 1),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 4, 1), 1)
        ), daily.submissionTrends());
        assertEquals(List.of(
                new ApplicationSubmissionTrend(LocalDate.of(2026, 3, 1), 2),
                new ApplicationSubmissionTrend(LocalDate.of(2026, 4, 1), 1)
        ), monthly.submissionTrends());
    }

    @Test
    void validatesDateFormatOrderAndIntervalBeforeQueryingApplications() {
        assertThrows(
                InvalidPlacementAnalyticsRequestException.class,
                () -> analyticsService.getAnalytics(studentPrincipal, "2026/03/01", null, null)
        );
        assertThrows(
                InvalidPlacementAnalyticsRequestException.class,
                () -> analyticsService.getAnalytics(studentPrincipal, "2026-03-02", "2026-03-01", null)
        );
        assertThrows(
                InvalidPlacementAnalyticsRequestException.class,
                () -> analyticsService.getAnalytics(studentPrincipal, null, null, "YEAR")
        );

        verify(applicationRepository, never()).findAnalyticsRows(eq(101L), any(), any());
        verify(learningRoadmapService, never()).getRoadmap(any());
    }

    @Test
    void rejectsNonStudentAndMissingProfilesBeforeQueryingData() {
        JwtPrincipal admin = new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
        assertThrows(
                AccessDeniedException.class,
                () -> analyticsService.getAnalytics(admin, null, null, null)
        );
        when(studentRepository.findOneByUser_Id(44L)).thenReturn(Optional.empty());
        assertThrows(
                StudentNotFoundException.class,
                () -> analyticsService.getApplicationHistory(
                        new JwtPrincipal(44L, "missing@example.com", UserRole.STUDENT),
                        0,
                        20
                )
        );

        verify(applicationRepository, never()).findAnalyticsRows(any(), any(), any());
        verify(applicationRepository, never()).findByStudent_Id(eq(101L), any(Pageable.class));
    }

    @Test
    void applicationHistoryUsesStudentScopedPaginationAndIncludesOrderedTransitions() {
        Application application = application(501L, student);
        var applicationPageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Order.desc("appliedAt"), Sort.Order.desc("id"))
        );
        when(applicationRepository.findByStudent_Id(101L, applicationPageable))
                .thenReturn(new PageImpl<>(List.of(application), applicationPageable, 1));
        ApplicationStatusHistory later = applicationHistory(
                application,
                2L,
                ApplicationStatus.PENDING,
                ApplicationStatus.SHORTLISTED,
                LocalDateTime.of(2026, 3, 2, 10, 0)
        );
        ApplicationStatusHistory initial = applicationHistory(
                application,
                1L,
                null,
                ApplicationStatus.PENDING,
                LocalDateTime.of(2026, 3, 1, 10, 0)
        );
        when(applicationStatusHistoryRepository
                .findAllByApplication_IdInOrderByChangedAtAscIdAsc(List.of(501L)))
                .thenReturn(List.of(later, initial));

        HistoryPageResponse<StudentApplicationHistoryEntry> response =
                analyticsService.getApplicationHistory(studentPrincipal, 0, 2);

        assertEquals(1, response.totalElements());
        assertEquals(2, response.size());
        assertEquals(true, response.legacyTransitionsMayBeMissing());
        StudentApplicationHistoryEntry entry = response.content().getFirst();
        assertEquals(501L, entry.applicationId());
        assertEquals("Backend Engineer", entry.jobTitle());
        assertEquals("Acme", entry.companyName());
        assertEquals(ApplicationStatus.PENDING, entry.currentStatus());
        assertEquals(Arrays.asList(null, ApplicationStatus.PENDING), entry.statusHistory().stream()
                .map(ApplicationStatusTransitionResponse::fromStatus)
                .toList());
        assertEquals(List.of(ApplicationStatus.PENDING, ApplicationStatus.SHORTLISTED),
                entry.statusHistory().stream().map(ApplicationStatusTransitionResponse::toStatus).toList());
        verify(applicationRepository).findByStudent_Id(101L, applicationPageable);
    }

    @Test
    void learningHistoryIsPagedAndReturnsSafeActorIdentifier() {
        User actor = org.mockito.Mockito.mock(User.class);
        when(actor.getId()).thenReturn(42L);
        StudentLearningProgressHistory history = new StudentLearningProgressHistory();
        history.setStudent(student);
        history.setSkillName("Python");
        history.setNormalizedSkillName("python");
        history.setFromStatus(null);
        history.setToStatus(LearningProgressStatus.IN_PROGRESS);
        history.setChangedAt(LocalDateTime.of(2026, 3, 1, 10, 0));
        history.setActor(actor);
        var pageable = PageRequest.of(
                1,
                1,
                Sort.by(Sort.Order.desc("changedAt"), Sort.Order.desc("id"))
        );
        when(progressHistoryRepository.findAllByStudent_Id(101L, pageable))
                .thenReturn(new PageImpl<>(List.of(history), pageable, 2));

        HistoryPageResponse<StudentLearningProgressHistoryEntry> response =
                analyticsService.getLearningProgressHistory(studentPrincipal, 1, 1);

        assertEquals(1, response.page());
        assertEquals(2, response.totalElements());
        assertEquals(2, response.totalPages());
        assertEquals(true, response.legacyTransitionsMayBeMissing());
        assertEquals("Python", response.content().getFirst().skillName());
        assertEquals(null, response.content().getFirst().previousStatus());
        assertEquals(LearningProgressStatus.IN_PROGRESS, response.content().getFirst().newStatus());
        assertEquals(42L, response.content().getFirst().actorUserId());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(progressHistoryRepository).findAllByStudent_Id(eq(101L), pageableCaptor.capture());
        assertEquals(1, pageableCaptor.getValue().getPageNumber());
        assertEquals(1, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void invalidPaginationIsRejectedWithoutQueryingHistoryRepositories() {
        assertThrows(
                InvalidPlacementAnalyticsRequestException.class,
                () -> analyticsService.getApplicationHistory(studentPrincipal, -1, 20)
        );
        assertThrows(
                InvalidPlacementAnalyticsRequestException.class,
                () -> analyticsService.getLearningProgressHistory(studentPrincipal, 0, 101)
        );

        verify(applicationRepository, never()).findByStudent_Id(any(), any(Pageable.class));
        verify(progressHistoryRepository, never()).findAllByStudent_Id(any(), any(Pageable.class));
    }

    private Student student(Long id) {
        Student student = new Student();
        student.setId(id);
        student.setFullName("Asha");
        student.setEmail("asha@example.com");
        return student;
    }

    private ApplicationAnalyticsRow row(String timestamp, ApplicationStatus status) {
        return row(timestamp, status, 1);
    }

    private ApplicationAnalyticsRow row(String timestamp, ApplicationStatus status, long count) {
        LocalDate date = LocalDateTime.parse(timestamp).toLocalDate();
        return new ApplicationAnalyticsRow() {
            @Override
            public LocalDate getApplicationDate() {
                return date;
            }

            @Override
            public ApplicationStatus getStatus() {
                return status;
            }

            @Override
            public long getApplicationCount() {
                return count;
            }
        };
    }

    private StudentLearningRoadmapResponse roadmap(
            int total,
            int completed,
            int inProgress,
            int notStarted,
            String percentage) {
        return new StudentLearningRoadmapResponse(
                "Asha",
                total,
                0,
                List.of(),
                completed,
                inProgress,
                notStarted,
                new BigDecimal(percentage)
        );
    }

    private Application application(Long id, Student student) {
        Company company = new Company();
        company.setId(31L);
        company.setCompanyName("Acme");
        Job job = new Job();
        job.setId(41L);
        job.setTitle("Backend Engineer");
        job.setCompany(company);
        Application application = new Application();
        application.setId(id);
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);
        application.setAppliedAt(LocalDateTime.of(2026, 3, 1, 10, 0));
        application.setUpdatedAt(LocalDateTime.of(2026, 3, 1, 10, 0));
        return application;
    }

    private ApplicationStatusHistory applicationHistory(
            Application application,
            Long id,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            LocalDateTime changedAt) {
        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setId(id);
        history.setApplication(application);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setChangedAt(changedAt);
        return history;
    }
}
