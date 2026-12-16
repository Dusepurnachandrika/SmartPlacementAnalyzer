package com.smartplacement.student;

import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobSkillMatchResponse;
import com.smartplacement.job.JobSkillMatchService;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.jobapplication.Application;
import com.smartplacement.jobapplication.ApplicationRepository;
import com.smartplacement.jobapplication.ApplicationStatus;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentDashboardService {

    private static final BigDecimal HIGH_MATCH_THRESHOLD = BigDecimal.valueOf(80);
    private static final BigDecimal LOW_MATCH_THRESHOLD = BigDecimal.valueOf(50);

    private final StudentRepository studentRepository;
    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final JobSkillMatchService jobSkillMatchService;

    public StudentDashboardService(
            StudentRepository studentRepository,
            ApplicationRepository applicationRepository,
            JobRepository jobRepository,
            JobSkillMatchService jobSkillMatchService) {
        this.studentRepository = studentRepository;
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.jobSkillMatchService = jobSkillMatchService;
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse getDashboard(JwtPrincipal principal) {
        Student student = requireStudent(principal);
        List<Application> applications = applicationRepository.findByStudent_Id(student.getId());
        List<Job> openJobs = jobRepository.findByStatus(JobStatus.OPEN);
        Set<Skill> savedSkills = student.getSkills();
        Set<String> savedSkillNames = savedSkills.stream()
                .map(Skill::getName)
                .map(SkillNameNormalizer::normalize)
                .collect(Collectors.toSet());

        EnumMap<ApplicationStatus, Integer> statusCounts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            statusCounts.put(status, 0);
        }

        Set<Long> appliedJobIds = new HashSet<>();
        List<DashboardJobMatch> highMatchJobs = new ArrayList<>();
        List<DashboardJobMatch> lowMatchJobs = new ArrayList<>();
        BigDecimal matchPercentageTotal = BigDecimal.ZERO;
        int applicationsIncludedInAverage = 0;

        for (Application application : applications) {
            statusCounts.compute(application.getStatus(), (status, count) -> count + 1);
            Job job = application.getJob();
            if (job == null) {
                continue;
            }
            appliedJobIds.add(job.getId());

            JobSkillMatchResponse match = jobSkillMatchService.calculate(job, savedSkills);
            DashboardJobMatch summary = new DashboardJobMatch(
                    match.jobId(),
                    match.jobTitle(),
                    job.getCompany().getCompanyName(),
                    match.matchPercentage(),
                    match.matchedSkills(),
                    match.missingSkills()
            );
            if (match.matchPercentage().compareTo(HIGH_MATCH_THRESHOLD) >= 0) {
                highMatchJobs.add(summary);
            }
            if (match.matchPercentage().compareTo(LOW_MATCH_THRESHOLD) < 0) {
                lowMatchJobs.add(summary);
            }
            if (application.getStatus() != ApplicationStatus.WITHDRAWN) {
                matchPercentageTotal = matchPercentageTotal.add(match.matchPercentage());
                applicationsIncludedInAverage++;
            }
        }

        BigDecimal averageMatchPercentage = applicationsIncludedInAverage == 0
                ? BigDecimal.ZERO.setScale(2)
                : matchPercentageTotal.divide(
                        BigDecimal.valueOf(applicationsIncludedInAverage),
                        2,
                        RoundingMode.HALF_UP
                );

        return new StudentDashboardResponse(
                student.getFullName(),
                student.getBranch(),
                student.getGraduationYear(),
                student.getCgpa(),
                savedSkills.size(),
                openJobs.size(),
                Math.toIntExact(jobRepository.countByJobType(JobType.INTERNSHIP)),
                Math.toIntExact(jobRepository.countByJobType(JobType.FULL_TIME)),
                applications.size(),
                statusCounts.get(ApplicationStatus.PENDING)
                        + statusCounts.get(ApplicationStatus.APPLIED)
                        + statusCounts.get(ApplicationStatus.ASSESSMENT)
                        + statusCounts.get(ApplicationStatus.INTERVIEW),
                statusCounts.get(ApplicationStatus.SHORTLISTED),
                statusCounts.get(ApplicationStatus.REJECTED),
                statusCounts.get(ApplicationStatus.WITHDRAWN),
                averageMatchPercentage,
                sortedByJobId(highMatchJobs),
                sortedByJobId(lowMatchJobs),
                findMissingSkills(openJobs, appliedJobIds, savedSkillNames),
                readiness(averageMatchPercentage, savedSkills.size())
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

    private List<MissingSkillSummary> findMissingSkills(
            List<Job> openJobs,
            Set<Long> appliedJobIds,
            Set<String> savedSkillNames) {
        Map<String, SkillRequirementCount> requirements = new LinkedHashMap<>();
        for (Job job : openJobs) {
            if (appliedJobIds.contains(job.getId())) {
                continue;
            }
            for (String skillName : jobSkillMatchService.requiredSkillNames(job.getRequiredSkills())) {
                String normalizedName = SkillNameNormalizer.normalize(skillName);
                if (savedSkillNames.contains(normalizedName)) {
                    continue;
                }
                requirements.computeIfAbsent(
                        normalizedName,
                        ignored -> new SkillRequirementCount(skillName)
                ).increment();
            }
        }
        return requirements.values().stream()
                .map(count -> new MissingSkillSummary(count.skillName(), count.jobCount()))
                .sorted(Comparator.comparing(
                        MissingSkillSummary::skillName,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();
    }

    private List<DashboardJobMatch> sortedByJobId(List<DashboardJobMatch> jobs) {
        return jobs.stream()
                .sorted(Comparator.comparing(DashboardJobMatch::jobId))
                .toList();
    }

    private PlacementReadiness readiness(BigDecimal averageMatchPercentage, int totalSkills) {
        if (averageMatchPercentage.compareTo(HIGH_MATCH_THRESHOLD) >= 0 && totalSkills >= 5) {
            return PlacementReadiness.READY;
        }
        if (averageMatchPercentage.compareTo(BigDecimal.valueOf(50)) >= 0 && totalSkills >= 3) {
            return PlacementReadiness.DEVELOPING;
        }
        return PlacementReadiness.NEEDS_IMPROVEMENT;
    }

    private static final class SkillRequirementCount {

        private final String skillName;
        private int jobCount;

        private SkillRequirementCount(String skillName) {
            this.skillName = skillName;
        }

        private void increment() {
            jobCount++;
        }

        private String skillName() {
            return skillName;
        }

        private int jobCount() {
            return jobCount;
        }
    }
}
