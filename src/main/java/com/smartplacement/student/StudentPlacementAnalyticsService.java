package com.smartplacement.student;

import com.smartplacement.jobapplication.Application;
import com.smartplacement.jobapplication.ApplicationAnalyticsRow;
import com.smartplacement.jobapplication.ApplicationRepository;
import com.smartplacement.jobapplication.ApplicationStatus;
import com.smartplacement.jobapplication.ApplicationStatusHistory;
import com.smartplacement.jobapplication.ApplicationStatusHistoryRepository;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentPlacementAnalyticsService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final String DATE_FILTER_SEMANTICS = "from and to are inclusive appliedAt dates; "
            + "application status counts use current statuses for matching submissions; learning statistics "
            + "use current recommended skills and are independent of these dates.";
    private static final AnalyticsHistoryCoverage HISTORY_COVERAGE = new AnalyticsHistoryCoverage(
            false,
            false,
            "Application submission dates remain available from appliedAt. Application status and learning "
                    + "progress transitions are available only from when history recording began; legacy "
                    + "transitions are not reconstructed."
    );

    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository applicationStatusHistoryRepository;
    private final StudentLearningProgressHistoryRepository progressHistoryRepository;
    private final StudentLearningRoadmapService learningRoadmapService;

    public StudentPlacementAnalyticsService(
            StudentRepository studentRepository,
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository applicationStatusHistoryRepository,
            StudentLearningProgressHistoryRepository progressHistoryRepository,
            StudentLearningRoadmapService learningRoadmapService) {
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.applicationStatusHistoryRepository = applicationStatusHistoryRepository;
        this.progressHistoryRepository = progressHistoryRepository;
        this.learningRoadmapService = learningRoadmapService;
    }

    @Transactional(readOnly = true)
    public StudentPlacementAnalyticsResponse getAnalytics(
            JwtPrincipal principal,
            String fromValue,
            String toValue,
            String intervalValue) {
        Student student = requireStudent(principal);
        AnalyticsFilter filter = parseFilter(fromValue, toValue, intervalValue);
        List<ApplicationAnalyticsRow> rows = applicationRepository.findAnalyticsRows(
                student.getId(),
                filter.fromInclusive(),
                filter.toExclusive()
        );

        EnumMap<ApplicationStatus, Long> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0L);
        }
        Map<LocalDate, Long> submissionsByPeriod = new TreeMap<>();
        long totalApplications = 0;
        for (ApplicationAnalyticsRow row : rows) {
            long applicationCount = row.getApplicationCount();
            counts.compute(row.getStatus(), (status, count) -> count + applicationCount);
            totalApplications += applicationCount;
            LocalDate periodStart = periodStart(row.getApplicationDate(), filter.interval());
            submissionsByPeriod.merge(periodStart, applicationCount, Long::sum);
        }

        long shortlisted = counts.get(ApplicationStatus.SHORTLISTED);
        long rejected = counts.get(ApplicationStatus.REJECTED);
        long denominator = shortlisted + rejected;
        BigDecimal shortlistingRate = denominator == 0
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(shortlisted)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);

        StudentLearningRoadmapResponse roadmap = learningRoadmapService.getRoadmap(principal);
        LearningProgressStatistics learningProgress = new LearningProgressStatistics(
                roadmap.totalRecommendedSkills(),
                roadmap.completedSkills(),
                roadmap.inProgressSkills(),
                roadmap.notStartedSkills(),
                roadmap.progressPercentage()
        );
        List<ApplicationSubmissionTrend> trends = submissionsByPeriod.entrySet().stream()
                .map(entry -> new ApplicationSubmissionTrend(entry.getKey(), entry.getValue()))
                .toList();

        return new StudentPlacementAnalyticsResponse(
                student.getFullName(),
                filter.from(),
                filter.to(),
                true,
                DATE_FILTER_SEMANTICS,
                filter.interval(),
                totalApplications,
                counts.get(ApplicationStatus.PENDING),
                shortlisted,
                rejected,
                counts.get(ApplicationStatus.WITHDRAWN),
                denominator,
                shortlistingRate,
                trends,
                learningProgress,
                HISTORY_COVERAGE
        );
    }

    @Transactional(readOnly = true)
    public HistoryPageResponse<StudentApplicationHistoryEntry> getApplicationHistory(
            JwtPrincipal principal,
            int pageNumber,
            int pageSize) {
        Student student = requireStudent(principal);
        Pageable pageable = pageRequest(
                pageNumber,
                pageSize,
                Sort.by(Sort.Order.desc("appliedAt"), Sort.Order.desc("id"))
        );
        Page<Application> applicationPage = applicationRepository.findByStudent_Id(student.getId(), pageable);
        List<Long> applicationIds = applicationPage.getContent().stream()
                .map(Application::getId)
                .toList();
        Map<Long, List<ApplicationStatusHistory>> historyByApplication = applicationIds.isEmpty()
                ? Map.of()
                : applicationStatusHistoryRepository
                        .findAllByApplication_IdInOrderByChangedAtAscIdAsc(applicationIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                history -> history.getApplication().getId(),
                                HashMap::new,
                                Collectors.toCollection(ArrayList::new)
                        ));

        List<StudentApplicationHistoryEntry> entries = applicationPage.getContent().stream()
                .map(application -> toApplicationHistoryEntry(
                        application,
                        historyByApplication.getOrDefault(application.getId(), List.of())
                ))
                .toList();
        return HistoryPageResponse.from(applicationPage, entries);
    }

    @Transactional(readOnly = true)
    public HistoryPageResponse<StudentLearningProgressHistoryEntry> getLearningProgressHistory(
            JwtPrincipal principal,
            int pageNumber,
            int pageSize) {
        Student student = requireStudent(principal);
        Pageable pageable = pageRequest(
                pageNumber,
                pageSize,
                Sort.by(Sort.Order.desc("changedAt"), Sort.Order.desc("id"))
        );
        Page<StudentLearningProgressHistory> historyPage =
                progressHistoryRepository.findAllByStudent_Id(student.getId(), pageable);
        List<StudentLearningProgressHistoryEntry> entries = historyPage.getContent().stream()
                .map(history -> {
                    var actor = history.getActor();
                    return new StudentLearningProgressHistoryEntry(
                            history.getSkillName(),
                            history.getFromStatus(),
                            history.getToStatus(),
                            history.getChangedAt(),
                            actor == null ? null : actor.getId()
                    );
                })
                .toList();
        return HistoryPageResponse.from(historyPage, entries);
    }

    private StudentApplicationHistoryEntry toApplicationHistoryEntry(
            Application application,
            List<ApplicationStatusHistory> statusHistory) {
        List<ApplicationStatusTransitionResponse> transitions = statusHistory.stream()
                .sorted(Comparator.comparing(ApplicationStatusHistory::getChangedAt)
                        .thenComparing(ApplicationStatusHistory::getId))
                .map(history -> new ApplicationStatusTransitionResponse(
                        history.getFromStatus(),
                        history.getToStatus(),
                        history.getChangedAt()
                ))
                .toList();
        return new StudentApplicationHistoryEntry(
                application.getId(),
                application.getJob() == null ? null : application.getJob().getId(),
                application.getJob() == null
                        ? application.getExternalJobTitle()
                        : application.getJob().getTitle(),
                application.getJob() == null ? null : application.getJob().getCompany().getId(),
                application.getJob() == null
                        ? application.getExternalCompanyName()
                        : application.getJob().getCompany().getCompanyName(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getUpdatedAt(),
                application.getSource(),
                application.getApplicationUrl(),
                application.getFollowUpDate(),
                application.getNotes(),
                transitions
        );
    }

    private Student requireStudent(JwtPrincipal principal) {
        if (principal == null || principal.role() != UserRole.STUDENT) {
            throw new AccessDeniedException("Access denied");
        }
        Long userId = principal.userId();
        if (userId == null || userId <= 0) {
            throw new AccessDeniedException("Access denied");
        }
        return studentRepository.findOneByUser_Id(userId)
                .orElseThrow(StudentNotFoundException::new);
    }

    private Pageable pageRequest(int pageNumber, int pageSize, Sort sort) {
        if (pageNumber < 0) {
            throw new InvalidPlacementAnalyticsRequestException("page must be zero or greater");
        }
        if (pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new InvalidPlacementAnalyticsRequestException("size must be between 1 and 100");
        }
        return PageRequest.of(pageNumber, pageSize, sort);
    }

    private AnalyticsFilter parseFilter(String fromValue, String toValue, String intervalValue) {
        LocalDate from = parseDate(fromValue, "from");
        LocalDate to = parseDate(toValue, "to");
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidPlacementAnalyticsRequestException("from must not be after to");
        }

        AnalyticsInterval interval = parseInterval(intervalValue);
        LocalDateTime fromInclusive = from == null ? null : from.atStartOfDay();
        LocalDateTime toExclusive = null;
        if (to != null) {
            try {
                toExclusive = to.plusDays(1).atStartOfDay();
            } catch (DateTimeException exception) {
                throw new InvalidPlacementAnalyticsRequestException("to is outside the supported date range");
            }
        }
        return new AnalyticsFilter(from, to, fromInclusive, toExclusive, interval);
    }

    private LocalDate parseDate(String value, String parameterName) {
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException exception) {
            throw new InvalidPlacementAnalyticsRequestException(
                    parameterName + " must use YYYY-MM-DD format"
            );
        }
    }

    private AnalyticsInterval parseInterval(String value) {
        if (value == null) {
            return AnalyticsInterval.MONTH;
        }
        try {
            return AnalyticsInterval.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidPlacementAnalyticsRequestException("interval must be DAY, WEEK, or MONTH");
        }
    }

    private LocalDate periodStart(LocalDate date, AnalyticsInterval interval) {
        return switch (interval) {
            case DAY -> date;
            case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> date.withDayOfMonth(1);
        };
    }

    private record AnalyticsFilter(
            LocalDate from,
            LocalDate to,
            LocalDateTime fromInclusive,
            LocalDateTime toExclusive,
            AnalyticsInterval interval) {
    }
}
