package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentLearningRoadmapService {

    private static final int GENERIC_ESTIMATED_DURATION_DAYS = 7;

    private final StudentSkillRecommendationService recommendationService;
    private final SkillLearningCatalog learningCatalog;
    private final StudentLearningProgressRepository progressRepository;

    public StudentLearningRoadmapService(
            StudentSkillRecommendationService recommendationService,
            SkillLearningCatalog learningCatalog,
            StudentLearningProgressRepository progressRepository) {
        this.recommendationService = recommendationService;
        this.learningCatalog = learningCatalog;
        this.progressRepository = progressRepository;
    }

    @Transactional(readOnly = true)
    public StudentLearningRoadmapResponse getRoadmap(JwtPrincipal principal) {
        StudentSkillRecommendationSnapshot snapshot =
                recommendationService.getRecommendationSnapshot(principal);
        List<SkillRecommendation> recommendations = uniqueRecommendations(
                snapshot.recommendations().recommendations()
        );
        Set<String> normalizedSkillNames = recommendations.stream()
                .map(SkillRecommendation::skillName)
                .map(SkillNameNormalizer::normalize)
                .collect(Collectors.toSet());
        Map<String, LearningProgressStatus> progressBySkill = normalizedSkillNames.isEmpty()
                ? Map.of()
                : progressRepository.findAllByStudent_IdAndNormalizedSkillNameIn(
                                snapshot.studentId(),
                                List.copyOf(normalizedSkillNames)
                        ).stream()
                        .collect(Collectors.toMap(
                                StudentLearningProgress::getNormalizedSkillName,
                                StudentLearningProgress::getProgressStatus
                        ));
        List<LearningRoadmapItem> roadmap = recommendations.stream()
                .map(recommendation -> toRoadmapItem(
                        recommendation,
                        progressBySkill.getOrDefault(
                                SkillNameNormalizer.normalize(recommendation.skillName()),
                                LearningProgressStatus.NOT_STARTED
                        )
                ))
                .sorted(Comparator
                        .comparingInt((LearningRoadmapItem item) -> priorityOrder(item.priority()))
                        .thenComparing(LearningRoadmapItem::skillName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        int totalDuration = roadmap.stream()
                .mapToInt(LearningRoadmapItem::estimatedDurationDays)
                .sum();
        int completedSkills = countWithStatus(roadmap, LearningProgressStatus.COMPLETED);
        int inProgressSkills = countWithStatus(roadmap, LearningProgressStatus.IN_PROGRESS);
        int notStartedSkills = countWithStatus(roadmap, LearningProgressStatus.NOT_STARTED);
        BigDecimal progressPercentage = roadmap.isEmpty()
                ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(completedSkills)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(roadmap.size()), 2, RoundingMode.HALF_UP);

        return new StudentLearningRoadmapResponse(
                snapshot.studentName(),
                roadmap.size(),
                totalDuration,
                roadmap,
                completedSkills,
                inProgressSkills,
                notStartedSkills,
                progressPercentage
        );
    }

    private List<SkillRecommendation> uniqueRecommendations(List<SkillRecommendation> recommendations) {
        Map<String, SkillRecommendation> unique = new LinkedHashMap<>();
        for (SkillRecommendation recommendation : recommendations) {
            String normalizedName = SkillNameNormalizer.normalize(recommendation.skillName());
            unique.merge(normalizedName, recommendation, this::preferRecommendation);
        }
        return List.copyOf(unique.values());
    }

    private SkillRecommendation preferRecommendation(
            SkillRecommendation current,
            SkillRecommendation candidate) {
        int demandComparison = Integer.compare(
                candidate.numberOfOpenJobsRequiringIt(),
                current.numberOfOpenJobsRequiringIt()
        );
        if (demandComparison > 0) {
            return candidate;
        }
        if (demandComparison == 0
                && String.CASE_INSENSITIVE_ORDER.compare(candidate.skillName(), current.skillName()) < 0) {
            return candidate;
        }
        return current;
    }

    private LearningRoadmapItem toRoadmapItem(
            SkillRecommendation recommendation,
            LearningProgressStatus progressStatus) {
        SkillLearningCatalog.Plan plan = learningCatalog.find(recommendation.skillName())
                .orElseGet(this::genericPlan);
        return new LearningRoadmapItem(
                recommendation.skillName(),
                recommendation.priority(),
                plan.learningLevel(),
                plan.estimatedDurationDays(),
                plan.description(),
                plan.learningObjectives(),
                plan.learningResources(),
                progressStatus
        );
    }

    private int countWithStatus(List<LearningRoadmapItem> roadmap, LearningProgressStatus status) {
        return (int) roadmap.stream()
                .filter(item -> item.progressStatus() == status)
                .count();
    }

    private SkillLearningCatalog.Plan genericPlan() {
        return new SkillLearningCatalog.Plan(
                LearningLevel.BEGINNER,
                GENERIC_ESTIMATED_DURATION_DAYS,
                "Generic estimate: allow about 7 days to identify the core concepts and practice the skill.",
                List.of(
                        "Identify the fundamental concepts and terminology.",
                        "Complete a small practice task using the skill."
                ),
                List.of()
        );
    }

    private int priorityOrder(SkillRecommendationPriority priority) {
        return switch (priority) {
            case HIGH -> 0;
            case MEDIUM -> 1;
            case LOW -> 2;
        };
    }
}
