package com.smartplacement.student;

import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobSkillMatchService;
import com.smartplacement.job.JobStatus;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentSkillRecommendationService {

    private static final int HIGH_PRIORITY_JOB_COUNT = 5;
    private static final int MEDIUM_PRIORITY_JOB_COUNT = 2;
    private static final int MAX_EXAMPLE_JOBS = 3;

    private final StudentRepository studentRepository;
    private final JobRepository jobRepository;
    private final JobSkillMatchService jobSkillMatchService;

    public StudentSkillRecommendationService(
            StudentRepository studentRepository,
            JobRepository jobRepository,
            JobSkillMatchService jobSkillMatchService) {
        this.studentRepository = studentRepository;
        this.jobRepository = jobRepository;
        this.jobSkillMatchService = jobSkillMatchService;
    }

    @Transactional(readOnly = true)
    public SkillRecommendationResponse getRecommendations(JwtPrincipal principal) {
        Student student = requireStudent(principal);
        return buildRecommendations(student);
    }

    @Transactional(readOnly = true)
    public StudentSkillRecommendationSnapshot getRecommendationSnapshot(JwtPrincipal principal) {
        Student student = requireStudent(principal);
        return new StudentSkillRecommendationSnapshot(
                student.getId(),
                student.getFullName(),
                buildRecommendations(student)
        );
    }

    @Transactional(readOnly = true)
    public StudentLearningProfileSnapshot getLearningProfileSnapshot(JwtPrincipal principal) {
        Student student = requireStudent(principal);
        return new StudentLearningProfileSnapshot(
                student.getId(),
                student.getFullName(),
                student.getTargetRole(),
                student.getSkills().stream().map(Skill::getName).toList()
        );
    }

    private SkillRecommendationResponse buildRecommendations(Student student) {
        Set<String> savedSkills = student.getSkills().stream()
                .map(Skill::getName)
                .map(SkillNameNormalizer::normalize)
                .collect(Collectors.toSet());
        List<Job> openJobs = jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN);
        Map<String, RecommendationAccumulator> recommendations = new LinkedHashMap<>();

        for (Job job : openJobs) {
            for (String requiredSkill : jobSkillMatchService.requiredSkillNames(job.getRequiredSkills())) {
                String normalizedSkill = SkillNameNormalizer.normalize(requiredSkill);
                if (savedSkills.contains(normalizedSkill)) {
                    continue;
                }
                RecommendationAccumulator accumulator = recommendations.computeIfAbsent(
                        normalizedSkill,
                        ignored -> new RecommendationAccumulator(requiredSkill)
                );
                accumulator.addJob(job);
            }
        }

        List<SkillRecommendation> results = recommendations.values().stream()
                .map(this::toRecommendation)
                .sorted(Comparator
                        .comparingInt(SkillRecommendation::numberOfOpenJobsRequiringIt)
                        .reversed()
                        .thenComparing(SkillRecommendation::skillName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new SkillRecommendationResponse(openJobs.size(), results.size(), results);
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

    private SkillRecommendation toRecommendation(RecommendationAccumulator accumulator) {
        int jobCount = accumulator.jobCount();
        SkillRecommendationPriority priority = jobCount >= HIGH_PRIORITY_JOB_COUNT
                ? SkillRecommendationPriority.HIGH
                : jobCount >= MEDIUM_PRIORITY_JOB_COUNT
                        ? SkillRecommendationPriority.MEDIUM
                        : SkillRecommendationPriority.LOW;
        return new SkillRecommendation(
                accumulator.skillName(),
                jobCount,
                priority,
                List.copyOf(accumulator.exampleJobs())
        );
    }

    private static final class RecommendationAccumulator {

        private final String skillName;
        private final List<SkillRecommendationExampleJob> exampleJobs = new ArrayList<>();
        private int jobCount;

        private RecommendationAccumulator(String skillName) {
            this.skillName = skillName;
        }

        private void addJob(Job job) {
            jobCount++;
            if (exampleJobs.size() < MAX_EXAMPLE_JOBS) {
                String companyName = job.getCompany() == null ? null : job.getCompany().getCompanyName();
                exampleJobs.add(new SkillRecommendationExampleJob(
                        job.getId(),
                        job.getTitle(),
                        companyName
                ));
            }
        }

        private String skillName() {
            return skillName;
        }

        private int jobCount() {
            return jobCount;
        }

        private List<SkillRecommendationExampleJob> exampleJobs() {
            return exampleJobs;
        }
    }
}
