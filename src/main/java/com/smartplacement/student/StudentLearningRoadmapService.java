package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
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
    private final CareerRoleCatalog roleCatalog;
    private final SkillLearningCatalog learningCatalog;
    private final StudentLearningProgressRepository progressRepository;

    public StudentLearningRoadmapService(
            StudentSkillRecommendationService recommendationService,
            CareerRoleCatalog roleCatalog,
            SkillLearningCatalog learningCatalog,
            StudentLearningProgressRepository progressRepository) {
        this.recommendationService = recommendationService;
        this.roleCatalog = roleCatalog;
        this.learningCatalog = learningCatalog;
        this.progressRepository = progressRepository;
    }

    @Transactional(readOnly = true)
    public StudentLearningRoadmapResponse getRoadmap(JwtPrincipal principal) {
        StudentLearningProfileSnapshot snapshot =
                recommendationService.getLearningProfileSnapshot(principal);
        List<String> availableRoles = roleCatalog.roleNames();
        CareerRoleCatalog.CareerRole role = roleCatalog.findRole(snapshot.targetRole()).orElse(null);
        if (role == null) {
            return response(snapshot, null, availableRoles, List.of());
        }

        Set<String> masteredSkillNames = snapshot.skills().stream()
                .map(skill -> roleCatalog.canonicalSkillName(role.name(), skill))
                .map(SkillNameNormalizer::normalize)
                .collect(Collectors.toSet());
        List<String> progressSkillNames = role.requirements().stream()
                .flatMap(requirement -> requirement.names().stream())
                .map(SkillNameNormalizer::normalize)
                .distinct()
                .toList();
        Map<String, LearningProgressStatus> progressBySkill = progressSkillNames.isEmpty()
                ? Map.of()
                : progressRepository.findAllByStudent_IdAndNormalizedSkillNameIn(
                                snapshot.studentId(),
                                progressSkillNames
                        ).stream()
                        .collect(Collectors.toMap(
                                StudentLearningProgress::getNormalizedSkillName,
                                StudentLearningProgress::getProgressStatus,
                                StudentLearningRoadmapService::preferProgress
                        ));

        List<LearningRoadmapItem> roadmap = role.requirements().stream()
                .map(requirement -> toRoadmapItem(
                        requirement,
                        masteredSkillNames.contains(SkillNameNormalizer.normalize(requirement.skillName())),
                        progressBySkill
                ))
                .toList();
        return response(snapshot, role.name(), availableRoles, roadmap);
    }

    private StudentLearningRoadmapResponse response(
            StudentLearningProfileSnapshot snapshot,
            String targetRole,
            List<String> availableRoles,
            List<LearningRoadmapItem> roadmap) {
        int totalDuration = roadmap.stream()
                .filter(item -> item.progressStatus() != LearningProgressStatus.COMPLETED)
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
                progressPercentage,
                targetRole,
                availableRoles
        );
    }

    private LearningRoadmapItem toRoadmapItem(
            CareerRoleCatalog.Requirement requirement,
            boolean mastered,
            Map<String, LearningProgressStatus> progressBySkill) {
        LearningProgressStatus progressStatus = mastered
                ? LearningProgressStatus.COMPLETED
                : progressStatus(requirement, progressBySkill);
        SkillLearningCatalog.Plan plan = learningCatalog.find(requirement.skillName())
                .orElseGet(this::genericPlan);
        return new LearningRoadmapItem(
                requirement.skillName(),
                requirement.priority(),
                plan.learningLevel(),
                plan.estimatedDurationDays(),
                plan.description(),
                plan.learningObjectives(),
                plan.learningResources(),
                progressStatus,
                mastered
        );
    }

    private LearningProgressStatus progressStatus(
            CareerRoleCatalog.Requirement requirement,
            Map<String, LearningProgressStatus> progressBySkill) {
        return requirement.names().stream()
                .map(SkillNameNormalizer::normalize)
                .map(progressBySkill::get)
                .filter(status -> status != null)
                .reduce(StudentLearningRoadmapService::preferProgress)
                .orElse(LearningProgressStatus.NOT_STARTED);
    }

    private static LearningProgressStatus preferProgress(
            LearningProgressStatus current,
            LearningProgressStatus candidate) {
        return progressRank(candidate) > progressRank(current) ? candidate : current;
    }

    private static int progressRank(LearningProgressStatus status) {
        return switch (status) {
            case NOT_STARTED -> 0;
            case IN_PROGRESS -> 1;
            case COMPLETED -> 2;
        };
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
}
