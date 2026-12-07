package com.smartplacement.student;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentLearningProgressService {

    private final StudentSkillRecommendationService recommendationService;
    private final StudentRepository studentRepository;
    private final StudentLearningProgressRepository progressRepository;
    private final StudentLearningProgressHistoryRepository progressHistoryRepository;
    private final UserRepository userRepository;

    public StudentLearningProgressService(
            StudentSkillRecommendationService recommendationService,
            StudentRepository studentRepository,
            StudentLearningProgressRepository progressRepository,
            StudentLearningProgressHistoryRepository progressHistoryRepository,
            UserRepository userRepository) {
        this.recommendationService = recommendationService;
        this.studentRepository = studentRepository;
        this.progressRepository = progressRepository;
        this.progressHistoryRepository = progressHistoryRepository;
        this.userRepository = userRepository;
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
        StudentSkillRecommendationSnapshot snapshot =
                recommendationService.getRecommendationSnapshot(principal);
        SkillRecommendation recommendation = snapshot.recommendations().recommendations().stream()
                .filter(item -> SkillNameNormalizer.normalize(item.skillName()).equals(normalizedSkillName))
                .findFirst()
                .orElseThrow(() -> new InvalidLearningProgressException(
                        "Skill is not currently recommended for this student"
                ));

        Student student = studentRepository.findByIdForUpdate(snapshot.studentId())
                .orElseThrow(StudentNotFoundException::new);
        String canonicalSkillName = recommendation.skillName();
        String canonicalNormalizedSkillName = SkillNameNormalizer.normalize(canonicalSkillName);
        StudentLearningProgress existingProgress = progressRepository
                .findByStudent_IdAndNormalizedSkillName(student.getId(), canonicalNormalizedSkillName)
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
