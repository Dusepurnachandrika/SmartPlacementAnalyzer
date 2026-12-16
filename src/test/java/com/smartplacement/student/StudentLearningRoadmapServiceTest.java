package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class StudentLearningRoadmapServiceTest {

    @Mock
    private StudentSkillRecommendationService recommendationService;

    @Mock
    private StudentLearningProgressRepository progressRepository;

    private final CareerRoleCatalog roleCatalog = new CareerRoleCatalog();
    private final SkillLearningCatalog learningCatalog = new SkillLearningCatalog();
    private StudentLearningRoadmapService roadmapService;
    private final JwtPrincipal studentPrincipal =
            new JwtPrincipal(42L, "student@example.com", UserRole.STUDENT);

    @BeforeEach
    void setUp() {
        roadmapService = new StudentLearningRoadmapService(
                recommendationService,
                roleCatalog,
                learningCatalog,
                progressRepository
        );
    }

    @Test
    void javaBackendRoadmapWithNoExistingSkillsStartsWithFoundations() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot("Java Backend Developer", List.of()));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals("Java Backend Developer", response.targetRole());
        assertEquals(List.of("Core Java", "OOP", "Data Structures and Algorithms", "SQL"),
                response.roadmap().subList(0, 4).stream().map(LearningRoadmapItem::skillName).toList());
        assertEquals(response.totalRecommendedSkills(), response.roadmap().size());
        assertEquals(response.totalRecommendedSkills(), response.notStartedSkills());
        assertTrue(response.totalEstimatedDurationDays() > 0);
        assertTrue(response.roadmap().stream().allMatch(item ->
                !item.learningObjectives().isEmpty() && !item.learningResources().isEmpty()));
        assertEquals(new BigDecimal("0.00"), response.progressPercentage());
        verify(progressRepository).findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList());
    }

    @Test
    void savedSkillsAreMarkedMasteredAndOnlyOutstandingSkillsNeedLearningTime() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot("Java Backend Developer", List.of("Java", "SQL", "Git")));
        when(progressRepository.findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList()))
                .thenReturn(List.of(progress("spring boot", LearningProgressStatus.IN_PROGRESS)));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        LearningRoadmapItem java = item(response, "Core Java");
        LearningRoadmapItem sql = item(response, "SQL");
        LearningRoadmapItem spring = item(response, "Spring Boot");
        assertTrue(java.mastered());
        assertTrue(sql.mastered());
        assertEquals(LearningProgressStatus.COMPLETED, java.progressStatus());
        assertEquals(LearningProgressStatus.IN_PROGRESS, spring.progressStatus());
        assertEquals(3, response.completedSkills());
        assertEquals(1, response.inProgressSkills());
        assertEquals(
                response.totalRecommendedSkills() - response.completedSkills() - response.inProgressSkills(),
                response.notStartedSkills()
        );
        assertTrue(response.totalEstimatedDurationDays() < response.roadmap().stream()
                .mapToInt(LearningRoadmapItem::estimatedDurationDays)
                .sum());
        verify(progressRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void allRequiredSkillsMasteredProducesACompleteRoadmapAndNoOutstandingDays() {
        List<String> allJavaRoleSkills = roleCatalog.findRole("Java Backend Developer").orElseThrow()
                .requirements().stream().map(CareerRoleCatalog.Requirement::skillName).toList();
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot("Java Backend Developer", allJavaRoleSkills));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals(response.totalRecommendedSkills(), response.completedSkills());
        assertEquals(0, response.inProgressSkills());
        assertEquals(0, response.notStartedSkills());
        assertEquals(0, response.totalEstimatedDurationDays());
        assertEquals(new BigDecimal("100.00"), response.progressPercentage());
        assertTrue(response.roadmap().stream().allMatch(LearningRoadmapItem::mastered));
    }

    @Test
    void differentTargetRolesHaveDistinctRequirementsAndKeepStoredProgress() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot("Data Analyst", List.of()));
        when(progressRepository.findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList()))
                .thenReturn(List.of(
                        progress("sql", LearningProgressStatus.COMPLETED),
                        progress("statistics", LearningProgressStatus.IN_PROGRESS)
                ));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals("Data Analyst", response.targetRole());
        assertTrue(response.roadmap().stream().anyMatch(item -> item.skillName().equals("Statistics")));
        assertFalse(response.roadmap().stream().anyMatch(item -> item.skillName().equals("Spring Boot")));
        assertEquals(LearningProgressStatus.COMPLETED, item(response, "SQL").progressStatus());
        assertEquals(LearningProgressStatus.IN_PROGRESS, item(response, "Statistics").progressStatus());
        assertEquals(new BigDecimal("12.50"), response.progressPercentage());
    }

    @Test
    void missingRoleReturnsAvailableChoicesAndUsefulEmptyState() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot(null, List.of()));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals(null, response.targetRole());
        assertEquals(6, response.availableTargetRoles().size());
        assertTrue(response.roadmap().isEmpty());
        assertEquals(0, response.totalRecommendedSkills());
    }

    @Test
    void everySupportedRoleHasAPlanForEachRequiredSkill() {
        for (String roleName : roleCatalog.roleNames()) {
            CareerRoleCatalog.CareerRole role = roleCatalog.findRole(roleName).orElseThrow();
            for (CareerRoleCatalog.Requirement requirement : role.requirements()) {
                SkillLearningCatalog.Plan plan = learningCatalog.find(requirement.skillName()).orElseThrow();
                assertFalse(plan.description().isBlank(), requirement.skillName());
                assertFalse(plan.learningObjectives().isEmpty(), requirement.skillName());
                assertFalse(plan.learningResources().isEmpty(), requirement.skillName());
                assertTrue(plan.learningResources().stream()
                        .allMatch(resource -> resource.url().startsWith("https://")));
            }
        }
    }

    private StudentLearningProfileSnapshot snapshot(String targetRole, List<String> skills) {
        return new StudentLearningProfileSnapshot(101L, "Mina", targetRole, skills);
    }

    private LearningRoadmapItem item(StudentLearningRoadmapResponse response, String skillName) {
        return response.roadmap().stream()
                .filter(item -> item.skillName().equals(skillName))
                .findFirst()
                .orElseThrow();
    }

    private StudentLearningProgress progress(String normalizedSkillName, LearningProgressStatus status) {
        StudentLearningProgress progress = new StudentLearningProgress();
        progress.setNormalizedSkillName(normalizedSkillName);
        progress.setProgressStatus(status);
        return progress;
    }
}
