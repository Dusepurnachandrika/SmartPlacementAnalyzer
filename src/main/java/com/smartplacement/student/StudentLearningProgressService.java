package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentLearningProgressService {

    private final StudentSkillRecommendationService recommendationService;
    private final StudentRepository studentRepository;
    private final StudentLearningProgressRepository progressRepository;
    private final StudentLearningProgressHistoryRepository progressHistoryRepository;
    private final UserRepository userRepository;
    private final CareerRoleCatalog roleCatalog;

    public StudentLearningProgressService(
            StudentSkillRecommendationService recommendationService,
            StudentRepository studentRepository,
            StudentLearningProgressRepository progressRepository,
            StudentLearningProgressHistoryRepository progressHistoryRepository,
            UserRepository userRepository,
            CareerRoleCatalog roleCatalog) {
        this.recommendationService = recommendationService;
        this.studentRepository = studentRepository;
        this.progressRepository = progressRepository;
        this.progressHistoryRepository = progressHistoryRepository;
        this.userRepository = userRepository;
        this.roleCatalog = roleCatalog;
    }

    @Transactional
    public LearningRoadmapProgressResponse updateProgress(
            JwtPrincipal principal,
            LearningRoadmapProgressRequest request) {
        if (request == null || request.skillName() == null || request.skillName().isBlank()) {
            throw new InvalidLearningProgressException("skillName must not be blank");
        }
        if (request.skillName().trim().length() > 80) {
            throw new InvalidLearningProgressException("skillName must not exceed 80 characters");
        }
        if (request.status() == null) {
            throw new InvalidLearningProgressException("status must not be null");
        }

        String normalizedSkillName = SkillNameNormalizer.normalize(request.skillName());
        StudentLearningProfileSnapshot snapshot =
                recommendationService.getLearningProfileSnapshot(principal);
        CareerRoleCatalog.Requirement requirement = roleCatalog
                .findRequirement(snapshot.targetRole(), request.skillName())
                .filter(item -> item.names().stream()
                        .map(SkillNameNormalizer::normalize)
                        .anyMatch(normalizedSkillName::equals))
                .orElseThrow(() -> new InvalidLearningProgressException(
                        "Skill is not part of the selected career roadmap"
                ));
        String canonicalSkillName = requirement.skillName();
        boolean alreadyMastered = snapshot.skills().stream()
                .map(skill -> roleCatalog.canonicalSkillName(snapshot.targetRole(), skill))
                .map(SkillNameNormalizer::normalize)
                .anyMatch(SkillNameNormalizer.normalize(canonicalSkillName)::equals);
        if (alreadyMastered) {
            throw new InvalidLearningProgressException("Skill is already listed in your existing skills");
        }

        Student student = studentRepository.findByIdForUpdate(snapshot.studentId())
                .orElseThrow(StudentNotFoundException::new);
        String canonicalNormalizedSkillName = SkillNameNormalizer.normalize(canonicalSkillName);
        StudentLearningProgress existingProgress = requirement.names().stream()
                .map(SkillNameNormalizer::normalize)
                .distinct()
                .map(name -> progressRepository.findByStudent_IdAndNormalizedSkillName(student.getId(), name))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .orElse(null);
        LearningProgressStatus fromStatus = existingProgress == null
                ? null
                : existingProgress.getProgressStatus();
        StudentLearningProgress progress = existingProgress == null
                ? new StudentLearningProgress()
                : existingProgress;

        progress.setStudent(student);
        progress.setSkillName(canonicalSkillName);
        progress.setNormalizedSkillName(canonicalNormalizedSkillName);
        progress.setProgressStatus(request.status());
        progress.setUpdatedAt(LocalDateTime.now());

        StudentLearningProgress savedProgress = progressRepository.save(progress);
        StudentLearningProgressHistory history = new StudentLearningProgressHistory();
        history.setStudent(student);
        history.setSkillName(canonicalSkillName);
        history.setNormalizedSkillName(canonicalNormalizedSkillName);
        history.setFromStatus(fromStatus);
        history.setToStatus(savedProgress.getProgressStatus());
        history.setActor(userRepository.getReferenceById(principal.userId()));
        progressHistoryRepository.save(history);

        return new LearningRoadmapProgressResponse(
                savedProgress.getSkillName(),
                savedProgress.getProgressStatus()
        );
    }
}
