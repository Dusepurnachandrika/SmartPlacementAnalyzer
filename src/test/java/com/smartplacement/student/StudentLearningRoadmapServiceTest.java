package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import java.util.Map;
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

    private final SkillLearningCatalog learningCatalog = new SkillLearningCatalog();
    private StudentLearningRoadmapService roadmapService;
    private final JwtPrincipal studentPrincipal =
            new JwtPrincipal(42L, "student@example.com", UserRole.STUDENT);

    @BeforeEach
    void setUp() {
        roadmapService = new StudentLearningRoadmapService(
                recommendationService,
                learningCatalog,
                progressRepository
        );
    }

    @Test
    void catalogContainsRequestedSkillsWithLearningPlansAndHttpsResources() {
        Map<String, String> expectedResourceUrls = Map.ofEntries(
                Map.entry("Java", "https://dev.java/learn/"),
                Map.entry("Spring Boot", "https://spring.io/guides"),
                Map.entry("SQL", "https://www.postgresql.org/docs/current/tutorial.html"),
                Map.entry("MySQL", "https://dev.mysql.com/doc/refman/8.4/en/"),
                Map.entry("PostgreSQL", "https://www.postgresql.org/docs/current/tutorial.html"),
                Map.entry("REST API", "https://learn.microsoft.com/en-us/azure/architecture/best-practices/api-design"),
                Map.entry("Git", "https://git-scm.com/docs"),
                Map.entry("GitHub", "https://learn.github.com/skills"),
                Map.entry("Docker", "https://docs.docker.com/learn/"),
                Map.entry("Kubernetes", "https://kubernetes.io/docs/tutorials/"),
                Map.entry("AWS", "https://skillbuilder.aws/"),
                Map.entry("Azure", "https://learn.microsoft.com/en-us/training/azure/"),
                Map.entry("HTML", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content"),
                Map.entry("CSS", "https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics"),
                Map.entry("JavaScript", "https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide"),
                Map.entry("React", "https://react.dev/learn"),
                Map.entry("Python", "https://docs.python.org/3/tutorial/"),
                Map.entry("Data Structures and Algorithms",
                        "https://ocw.mit.edu/courses/6-006-introduction-to-algorithms-fall-2011/"),
                Map.entry("Operating Systems", "https://pages.cs.wisc.edu/~remzi/OSTEP/"),
                Map.entry("Computer Networks",
                        "https://www.cisco.com/site/us/en/learn/topics/networking/what-is-computer-networking.html")
        );

        for (Map.Entry<String, String> expected : expectedResourceUrls.entrySet()) {
            String skill = expected.getKey();
            SkillLearningCatalog.Plan plan = learningCatalog.find(skill).orElseThrow();
            assertFalse(plan.description().isBlank(), skill);
            assertFalse(plan.learningObjectives().isEmpty(), skill);
            assertFalse(plan.learningResources().isEmpty(), skill);
            assertTrue(plan.learningResources().stream().allMatch(resource -> resource.url().startsWith("https://")),
                    skill);
            assertEquals(expected.getValue(), plan.learningResources().getFirst().url(), skill);
            assertFalse(plan.learningResources().getFirst().title().isBlank(), skill);
        }

        LearningResource javaResource = learningCatalog.find("java").orElseThrow()
                .learningResources().getFirst();
        assertEquals("Java Learning", javaResource.title());
        assertEquals("https://dev.java/learn/", javaResource.url());
        LearningResource reactResource = learningCatalog.find(" REACT ").orElseThrow()
                .learningResources().getFirst();
        assertEquals("React Learn", reactResource.title());
        assertEquals("https://react.dev/learn", reactResource.url());
    }

    @Test
    void roadmapSortsByPriorityThenAlphabeticallyAndSumsSequentialDurations() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal)).thenReturn(snapshot(
                recommendation("zebra", SkillRecommendationPriority.LOW, 1),
                recommendation("SQL", SkillRecommendationPriority.MEDIUM, 2),
                recommendation("React", SkillRecommendationPriority.HIGH, 5),
                recommendation("CSS", SkillRecommendationPriority.HIGH, 5)
        ));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals("Mina", response.studentName());
        assertEquals(4, response.totalRecommendedSkills());
        assertEquals(List.of("CSS", "React", "SQL", "zebra"), response.roadmap().stream()
                .map(LearningRoadmapItem::skillName)
                .toList());
        assertEquals(List.of(
                SkillRecommendationPriority.HIGH,
                SkillRecommendationPriority.HIGH,
                SkillRecommendationPriority.MEDIUM,
                SkillRecommendationPriority.LOW
        ), response.roadmap().stream().map(LearningRoadmapItem::priority).toList());
        assertEquals(38, response.totalEstimatedDurationDays());
        assertEquals(0, response.completedSkills());
        assertEquals(0, response.inProgressSkills());
        assertEquals(4, response.notStartedSkills());
        assertEquals(new BigDecimal("0.00"), response.progressPercentage());
        assertTrue(response.roadmap().stream()
                .allMatch(item -> item.progressStatus() == LearningProgressStatus.NOT_STARTED));
        verify(progressRepository).findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList());
        verify(progressRepository, never()).findAllByStudent_IdAndNormalizedSkillNameIn(eq(202L), anyList());
    }

    @Test
    void roadmapIncludesProgressSummaryAndCompletionPercentage() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal)).thenReturn(snapshot(
                recommendation("Java", SkillRecommendationPriority.HIGH, 5),
                recommendation("Python", SkillRecommendationPriority.MEDIUM, 2),
                recommendation("SQL", SkillRecommendationPriority.LOW, 1)
        ));
        when(progressRepository.findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList()))
                .thenReturn(List.of(
                        progress("java", LearningProgressStatus.COMPLETED),
                        progress("python", LearningProgressStatus.IN_PROGRESS)
                ));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals(1, response.completedSkills());
        assertEquals(1, response.inProgressSkills());
        assertEquals(1, response.notStartedSkills());
        assertEquals(new BigDecimal("33.33"), response.progressPercentage());
        assertEquals(
                LearningProgressStatus.COMPLETED,
                response.roadmap().stream()
                        .filter(item -> item.skillName().equals("Java"))
                        .findFirst().orElseThrow().progressStatus()
        );
        verify(progressRepository).findAllByStudent_IdAndNormalizedSkillNameIn(eq(101L), anyList());
        verify(progressRepository, never()).findAllByStudent_IdAndNormalizedSkillNameIn(eq(202L), anyList());
    }

    @Test
    void duplicateSkillsAreDeduplicatedCaseInsensitivelyAndHighestDemandIsKept() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal)).thenReturn(snapshot(
                recommendation("java", SkillRecommendationPriority.MEDIUM, 3),
                recommendation("JAVA", SkillRecommendationPriority.HIGH, 5)
        ));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals(1, response.totalRecommendedSkills());
        assertEquals(14, response.totalEstimatedDurationDays());
        assertEquals("JAVA", response.roadmap().getFirst().skillName());
        assertEquals(SkillRecommendationPriority.HIGH, response.roadmap().getFirst().priority());
        assertEquals("Java Learning", response.roadmap().getFirst().learningResources().getFirst().title());
    }

    @Test
    void catalogLookupIsCaseInsensitiveAndTrimsWhitespace() {
        assertEquals(
                learningCatalog.find("Spring Boot"),
                learningCatalog.find("  sPrInG bOoT ")
        );
    }

    @Test
    void unknownSkillGetsGenericEstimateWithoutFabricatedResources() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal)).thenReturn(snapshot(
                recommendation("Specialized Framework", SkillRecommendationPriority.LOW, 1)
        ));

        LearningRoadmapItem item = roadmapService.getRoadmap(studentPrincipal).roadmap().getFirst();

        assertEquals(7, item.estimatedDurationDays());
        assertEquals(LearningLevel.BEGINNER, item.learningLevel());
        assertTrue(item.description().contains("Generic estimate"));
        assertTrue(item.learningResources().isEmpty());
    }

    @Test
    void emptyRecommendationsReturnEmptyRoadmapAndZeroTotals() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal)).thenReturn(snapshot());

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals("Mina", response.studentName());
        assertEquals(0, response.totalRecommendedSkills());
        assertEquals(0, response.totalEstimatedDurationDays());
        assertEquals(0, response.completedSkills());
        assertEquals(0, response.inProgressSkills());
        assertEquals(0, response.notStartedSkills());
        assertEquals(new BigDecimal("0.00"), response.progressPercentage());
        assertTrue(response.roadmap().isEmpty());
    }

    @Test
    void missingStudentProfileErrorIsPropagatedFromRecommendationService() {
        when(recommendationService.getRecommendationSnapshot(studentPrincipal))
                .thenThrow(new StudentNotFoundException());

        assertThrows(StudentNotFoundException.class, () -> roadmapService.getRoadmap(studentPrincipal));
    }

    private StudentSkillRecommendationSnapshot snapshot(SkillRecommendation... recommendations) {
        List<SkillRecommendation> items = List.of(recommendations);
        return new StudentSkillRecommendationSnapshot(
                101L,
                "Mina",
                new SkillRecommendationResponse(4, items.size(), items)
        );
    }

    private SkillRecommendation recommendation(
            String skillName,
            SkillRecommendationPriority priority,
            int demand) {
        return new SkillRecommendation(skillName, demand, priority, List.of());
    }

    private StudentLearningProgress progress(String normalizedSkillName, LearningProgressStatus status) {
        StudentLearningProgress progress = new StudentLearningProgress();
        progress.setNormalizedSkillName(normalizedSkillName);
        progress.setProgressStatus(status);
        return progress;
    }
}
