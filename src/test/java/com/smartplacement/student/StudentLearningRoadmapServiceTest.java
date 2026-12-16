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
        assertEquals(List.of("Java", "OOP", "Collections", "SQL"),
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

        LearningRoadmapItem java = item(response, "Java");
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
        assertEquals(new BigDecimal("14.29"), response.progressPercentage());
    }

    @Test
    void missingRoleReturnsAvailableChoicesAndUsefulEmptyState() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(snapshot(null, List.of()));

        StudentLearningRoadmapResponse response = roadmapService.getRoadmap(studentPrincipal);

        assertEquals(null, response.targetRole());
        assertEquals(20, response.availableTargetRoles().size());
        assertEquals(20, roleCatalog.roleNames().stream().distinct().count());
        assertTrue(response.roadmap().isEmpty());
        assertEquals(0, response.totalRecommendedSkills());
    }

    @Test
    void allTwentySupportedRolesHaveTheirExpectedRoleSpecificSkills() throws NoSuchFieldException {
        Map<String, List<String>> expectedSkills = Map.ofEntries(
                Map.entry("Java Backend Developer", List.of(
                        "Java", "OOP", "Collections", "SQL", "Git", "Maven",
                        "Data Structures and Algorithms", "Spring Boot", "REST APIs", "Hibernate/JPA", "JUnit")),
                Map.entry("Python Developer", List.of(
                        "Python", "OOP in Python", "SQL", "Git", "Data Structures and Algorithms",
                        "Django or Flask", "REST APIs", "Testing with pytest")),
                Map.entry("Full Stack Developer", List.of(
                        "HTML", "CSS", "SQL", "Git", "Testing", "JavaScript", "TypeScript", "React",
                        "Node.js", "Express.js", "REST API Integration")),
                Map.entry("Frontend Developer", List.of(
                        "HTML", "CSS", "Responsive Design", "Accessibility", "Git", "JavaScript",
                        "TypeScript", "React", "REST API Integration")),
                Map.entry("Backend Developer", List.of(
                        "HTTP Fundamentals", "Backend Fundamentals", "SQL", "Git", "Testing",
                        "Data Modeling", "REST APIs", "Authentication", "Basic System Design")),
                Map.entry("React Developer", List.of(
                        "HTML", "CSS", "Git", "JavaScript", "TypeScript", "React", "JSX",
                        "State Management", "REST API Integration", "Component Testing")),
                Map.entry("Android Developer", List.of(
                        "Kotlin", "Git", "Android SDK", "Jetpack Compose", "Android Architecture",
                        "REST APIs", "Local Data Persistence", "Android Testing")),
                Map.entry("iOS Developer", List.of(
                        "Swift", "Git", "iOS SDK", "SwiftUI", "iOS Architecture",
                        "REST API Integration", "Local Data Persistence", "XCTest")),
                Map.entry("Data Analyst", List.of(
                        "SQL", "Excel", "Statistics", "Data Visualization", "Python for Data Analysis",
                        "Pandas", "Power BI or Tableau")),
                Map.entry("Data Scientist", List.of(
                        "Python", "SQL", "Statistics", "Jupyter Notebooks", "Data Visualization",
                        "Pandas", "Probability", "Machine Learning", "Feature Engineering")),
                Map.entry("Machine Learning Engineer", List.of(
                        "Python", "Statistics", "Probability", "Feature Engineering", "Machine Learning",
                        "PyTorch", "Docker", "CI/CD", "Model Serving", "MLOps")),
                Map.entry("AI Engineer", List.of(
                        "Python", "LLM Fundamentals", "Prompt Engineering", "AI Safety", "LLM API Integration",
                        "Retrieval-Augmented Generation", "Vector Databases", "LLM Evaluation")),
                Map.entry("DevOps Engineer", List.of(
                        "Linux", "Shell Scripting", "Git", "Cloud Fundamentals", "Networking", "Docker",
                        "CI/CD", "Terraform", "Monitoring and Observability", "Kubernetes")),
                Map.entry("Cloud Engineer", List.of(
                        "Cloud Fundamentals", "Linux", "Networking", "AWS", "IAM", "Cloud Networking",
                        "Terraform", "Docker", "Monitoring and Observability", "Kubernetes")),
                Map.entry("Cybersecurity Analyst", List.of(
                        "Security Fundamentals", "Linux", "Python Scripting", "Networking", "IAM",
                        "Vulnerability Management", "SIEM", "Incident Response")),
                Map.entry("Software Engineer", List.of(
                        "Programming Fundamentals", "OOP", "SQL", "Git", "Testing",
                        "Data Structures and Algorithms", "Operating Systems", "Computer Networks", "Basic System Design")),
                Map.entry("QA Automation Engineer", List.of(
                        "Testing", "Test Design", "Python", "Git", "SQL",
                        "Testing with pytest", "Playwright", "API Testing", "CI/CD")),
                Map.entry("Database Administrator", List.of(
                        "SQL", "DBMS", "Linux", "PostgreSQL", "Backup and Recovery",
                        "Database Security", "Monitoring and Observability", "Performance Tuning")),
                Map.entry("Data Engineer", List.of(
                        "Python", "SQL", "Git", "Data Modeling", "ETL", "Data Warehousing",
                        "Apache Airflow", "AWS", "Docker", "Apache Spark")),
                Map.entry(".NET Developer", List.of(
                        "C#", "OOP in C#", "SQL Server", "Git", ".NET", "ASP.NET Core",
                        "REST APIs", "Entity Framework Core", "xUnit"))
        );
        assertEquals(List.of(
                "Java Backend Developer", "Python Developer", "Full Stack Developer", "Frontend Developer",
                "Backend Developer", "React Developer", "Android Developer", "iOS Developer", "Data Analyst",
                "Data Scientist", "Machine Learning Engineer", "AI Engineer", "DevOps Engineer", "Cloud Engineer",
                "Cybersecurity Analyst", "Software Engineer", "QA Automation Engineer", "Database Administrator",
                "Data Engineer", ".NET Developer"
        ), roleCatalog.roleNames());
        assertEquals(roleCatalog.roleNames().size(), expectedSkills.size());
        String targetRolePattern = StudentProfileUpdateRequest.class.getDeclaredField("targetRole")
                .getAnnotation(jakarta.validation.constraints.Pattern.class)
                .regexp();
        for (String roleName : roleCatalog.roleNames()) {
            assertTrue(java.util.regex.Pattern.matches(targetRolePattern, roleName),
                    roleName + " must be valid in student profile updates");
        }

        for (String roleName : roleCatalog.roleNames()) {
            CareerRoleCatalog.CareerRole role = roleCatalog.findRole(roleName).orElseThrow();
            List<String> skills = role.requirements().stream()
                    .map(CareerRoleCatalog.Requirement::skillName)
                    .toList();
            assertEquals(expectedSkills.get(roleName), skills, roleName);
        }
        List<String> pythonSkills = expectedSkills.get("Python Developer");
        assertFalse(pythonSkills.contains("Java"));
        assertFalse(pythonSkills.contains("Spring Boot"));
        assertFalse(pythonSkills.contains("React"));
    }

    @Test
    void roleSpecificSkillsAndPlansDoNotContaminateUnrelatedPaths() {
        List<String> javaSkills = roleSkills("Java Backend Developer");
        List<String> pythonSkills = roleSkills("Python Developer");
        List<String> frontendSkills = roleSkills("Frontend Developer");
        List<String> dataAnalystSkills = roleSkills("Data Analyst");
        List<String> mlEngineerSkills = roleSkills("Machine Learning Engineer");
        List<String> aiEngineerSkills = roleSkills("AI Engineer");
        List<String> dotnetSkills = roleSkills(".NET Developer");

        assertFalse(pythonSkills.contains("Java"));
        assertFalse(pythonSkills.contains("Spring Boot"));
        assertFalse(javaSkills.contains("Django or Flask"));
        assertFalse(frontendSkills.contains("Node.js"));
        assertFalse(frontendSkills.contains("Express.js"));
        assertFalse(frontendSkills.contains("Spring Boot"));
        assertTrue(dataAnalystSkills.containsAll(List.of(
                "SQL", "Excel", "Statistics", "Data Visualization", "Python for Data Analysis",
                "Pandas", "Power BI or Tableau"
        )));
        assertFalse(dataAnalystSkills.contains("Spring Boot"));
        assertFalse(dataAnalystSkills.contains("React"));
        assertTrue(dotnetSkills.contains("OOP in C#"));
        assertFalse(dotnetSkills.contains("OOP"));

        assertTrue(mlEngineerSkills.containsAll(List.of(
                "Probability", "Feature Engineering", "Machine Learning", "PyTorch", "Model Serving", "MLOps"
        )));
        assertFalse(mlEngineerSkills.contains("Prompt Engineering"));
        assertFalse(mlEngineerSkills.contains("LLM Fundamentals"));
        assertTrue(aiEngineerSkills.containsAll(List.of(
                "LLM Fundamentals", "Prompt Engineering", "LLM API Integration",
                "Retrieval-Augmented Generation", "Vector Databases", "LLM Evaluation"
        )));
        assertFalse(aiEngineerSkills.contains("PyTorch"));
        assertFalse(aiEngineerSkills.contains("MLOps"));

        SkillLearningCatalog.Plan analysisPython = learningCatalog.find("Python for Data Analysis").orElseThrow();
        SkillLearningCatalog.Plan generalPython = learningCatalog.find("Python").orElseThrow();
        assertTrue(analysisPython.description().contains("datasets"));
        assertFalse(analysisPython.description().equals(generalPython.description()));
        assertEquals("Python for Data Analysis", roleCatalog.canonicalSkillName("Data Analyst", "Python"));
        SkillLearningCatalog.Plan llmApi = learningCatalog.find("LLM API Integration").orElseThrow();
        assertTrue(llmApi.description().contains("language model API"));
        assertFalse(llmApi.description().contains("client application"));
        assertFalse(learningCatalog.find("LLM Evaluation").orElseThrow().description()
                .equals(learningCatalog.find("Model Evaluation").orElseThrow().description()));
        SkillLearningCatalog.Plan dotnetOop = learningCatalog.find("OOP in C#").orElseThrow();
        assertTrue(dotnetOop.description().contains("C#"));
        assertTrue(dotnetOop.learningResources().stream()
                .allMatch(resource -> resource.url().contains("learn.microsoft.com")));
        assertTrue(learningCatalog.find("Testing").orElseThrow().learningResources().stream()
                .allMatch(resource -> resource.url().contains("istqb.org")));
    }

    @Test
    void everyRoleHasCuratedPlansAndBeginnerToAdvancedLearningOrder() {
        for (String roleName : roleCatalog.roleNames()) {
            CareerRoleCatalog.CareerRole role = roleCatalog.findRole(roleName).orElseThrow();
            int previousLevel = LearningLevel.BEGINNER.ordinal();
            for (CareerRoleCatalog.Requirement requirement : role.requirements()) {
                SkillLearningCatalog.Plan plan = learningCatalog.find(requirement.skillName()).orElseThrow();
                assertFalse(plan.description().isBlank(), requirement.skillName());
                assertFalse(plan.learningObjectives().isEmpty(), requirement.skillName());
                assertFalse(plan.learningResources().isEmpty(), requirement.skillName());
                assertTrue(plan.learningResources().stream()
                        .allMatch(resource -> resource.url().startsWith("https://")));
                assertTrue(plan.learningLevel().ordinal() >= previousLevel,
                        roleName + " should progress from beginner to advanced at " + requirement.skillName());
                previousLevel = plan.learningLevel().ordinal();
            }
        }
    }

    private StudentLearningProfileSnapshot snapshot(String targetRole, List<String> skills) {
        return new StudentLearningProfileSnapshot(101L, "Mina", targetRole, skills);
    }

    private List<String> roleSkills(String roleName) {
        return roleCatalog.findRole(roleName).orElseThrow().requirements().stream()
                .map(CareerRoleCatalog.Requirement::skillName)
                .toList();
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
