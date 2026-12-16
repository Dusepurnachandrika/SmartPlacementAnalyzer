package com.smartplacement.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.auth.AuthController;
import com.smartplacement.auth.AuthExceptionHandler;
import com.smartplacement.auth.AdminUserController;
import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyController;
import com.smartplacement.company.CompanyNotFoundException;
import com.smartplacement.company.CompanyRequest;
import com.smartplacement.company.CompanyService;
import com.smartplacement.common.web.HealthController;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobController;
import com.smartplacement.job.JobExceptionHandler;
import com.smartplacement.job.JobNotFoundException;
import com.smartplacement.job.JobRequest;
import com.smartplacement.job.JobService;
import com.smartplacement.job.InvalidJobRequestException;
import com.smartplacement.job.JobSkillMatchResponse;
import com.smartplacement.job.JobSkillMatchService;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.jobapplication.ApplicationController;
import com.smartplacement.jobapplication.ApplicationExceptionHandler;
import com.smartplacement.jobapplication.ApplicationResponse;
import com.smartplacement.jobapplication.ApplicationService;
import com.smartplacement.jobapplication.ApplicationStatus;
import com.smartplacement.student.StudentController;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentExceptionHandler;
import com.smartplacement.student.StudentDashboardResponse;
import com.smartplacement.student.StudentDashboardService;
import com.smartplacement.student.StudentNotFoundException;
import com.smartplacement.student.PlacementReadiness;
import com.smartplacement.student.SkillRecommendation;
import com.smartplacement.student.SkillRecommendationExampleJob;
import com.smartplacement.student.SkillRecommendationPriority;
import com.smartplacement.student.SkillRecommendationResponse;
import com.smartplacement.student.StudentRequest;
import com.smartplacement.student.StudentProfileUpdateRequest;
import com.smartplacement.student.StudentService;
import com.smartplacement.student.StudentSkillRecommendationService;
import com.smartplacement.student.StudentLearningRoadmapService;
import com.smartplacement.student.StudentLearningRoadmapResponse;
import com.smartplacement.student.StudentLearningProgressService;
import com.smartplacement.student.StudentPlacementAnalyticsService;
import com.smartplacement.student.StudentPlacementAnalyticsResponse;
import com.smartplacement.student.AnalyticsInterval;
import com.smartplacement.student.AnalyticsHistoryCoverage;
import com.smartplacement.student.HistoryPageResponse;
import com.smartplacement.student.LearningProgressStatistics;
import com.smartplacement.student.StudentApplicationHistoryEntry;
import com.smartplacement.student.StudentLearningProgressHistoryEntry;
import com.smartplacement.student.LearningProgressStatus;
import com.smartplacement.student.LearningRoadmapProgressRequest;
import com.smartplacement.student.LearningRoadmapProgressResponse;
import com.smartplacement.student.InvalidLearningProgressException;
import com.smartplacement.student.LearningLevel;
import com.smartplacement.student.LearningResource;
import com.smartplacement.student.LearningRoadmapItem;
import com.smartplacement.student.StudentSkillsRequest;
import com.smartplacement.student.StudentSkillsResponse;
import com.smartplacement.student.StudentSkillsService;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import com.smartplacement.user.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockHttpServletRequest;

@WebMvcTest(controllers = {
        AuthController.class,
        AdminUserController.class,
        CompanyController.class,
        JobController.class,
        StudentController.class,
        ApplicationController.class,
        HealthController.class
})
@Import({
        SecurityConfig.class,
        JwtTokenService.class,
        RestSecurityErrorHandler.class,
        AuthExceptionHandler.class,
        JobExceptionHandler.class,
        StudentExceptionHandler.class,
        ApplicationExceptionHandler.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=a-test-signing-key-with-at-least-32-bytes",
        "app.cors.allowed-origins=http://localhost:5173,http://localhost:5174"
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private StudentSkillsService studentSkillsService;

    @MockitoBean
    private StudentDashboardService studentDashboardService;

    @MockitoBean
    private StudentSkillRecommendationService studentSkillRecommendationService;

    @MockitoBean
    private StudentLearningRoadmapService studentLearningRoadmapService;

    @MockitoBean
    private StudentLearningProgressService studentLearningProgressService;

    @MockitoBean
    private StudentPlacementAnalyticsService studentPlacementAnalyticsService;

    @MockitoBean
    private CompanyService companyService;

    @MockitoBean
    private JobService jobService;

    @MockitoBean
    private JobSkillMatchService jobSkillMatchService;

    @MockitoBean
    private ApplicationService applicationService;

    @BeforeEach
    void setUp() {
        when(studentService.getAllStudents(any(JwtPrincipal.class))).thenReturn(List.of());
        when(studentService.getStudentById(eq(1L), any(JwtPrincipal.class))).thenReturn(student());
        when(studentService.getMyProfile(any(JwtPrincipal.class))).thenReturn(student());
        when(studentService.createStudent(any(StudentRequest.class))).thenReturn(student());
        when(studentService.updateStudent(eq(1L), any(StudentRequest.class), any(JwtPrincipal.class)))
                .thenReturn(student());
        when(studentService.updateMyProfile(
                any(JwtPrincipal.class),
                any(StudentProfileUpdateRequest.class)
        )).thenReturn(student());
        when(companyService.getAllCompanies()).thenReturn(List.of());
        when(companyService.getCompanyById(1L)).thenReturn(company());
        when(companyService.createCompany(any(CompanyRequest.class))).thenReturn(company());
        when(companyService.updateCompany(eq(1L), any(CompanyRequest.class)))
                .thenReturn(company());
        when(jobService.searchJobs(
                isNull(), isNull(), isNull(), any(JwtPrincipal.class))).thenReturn(List.of());
        when(jobService.searchJobsPage(
                isNull(), isNull(), isNull(), anyInt(), anyInt(), any(JwtPrincipal.class)))
                .thenReturn(Page.empty(PageRequest.of(0, 20)));
        when(jobService.getJobById(eq(1L), any(JwtPrincipal.class))).thenReturn(job());
        when(jobService.createJob(any(JobRequest.class), any(JwtPrincipal.class))).thenReturn(job());
        when(jobService.updateJob(eq(1L), any(JobRequest.class), any(JwtPrincipal.class))).thenReturn(job());
        when(applicationService.apply(any(JwtPrincipal.class), any())).thenReturn(applicationResponse());
        when(applicationService.getAll(any(JwtPrincipal.class))).thenReturn(List.of());
        when(applicationService.getPage(any(JwtPrincipal.class), anyInt(), anyInt()))
                .thenReturn(Page.empty(PageRequest.of(0, 20)));
        when(applicationService.getById(eq(1L), any(JwtPrincipal.class))).thenReturn(applicationResponse());
        when(applicationService.updateStatus(eq(1L), any(), any(JwtPrincipal.class)))
                .thenReturn(applicationResponse());
        when(applicationService.withdraw(eq(1L), any(JwtPrincipal.class))).thenReturn(applicationResponse());

        User companyUser = mock(User.class);
        when(companyUser.getId()).thenReturn(7L);
        when(companyUser.getFullName()).thenReturn("Test Company");
        when(companyUser.getEmail()).thenReturn("company@example.com");
        when(companyUser.getRole()).thenReturn(UserRole.COMPANY);
        when(userService.createCompanyUser(anyString(), anyString(), anyString())).thenReturn(companyUser);
    }

    @Test
    void studentApiRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentRoleCanAccessStudentApi() throws Exception {
        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/students/1")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
    }

    @Test
    void adminRoleCanAccessStudentApi() throws Exception {
        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/students/1")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void onlyStudentsCanAccessTheirOwnSkillsEndpoints() throws Exception {
        when(studentSkillsService.getSkills(any(JwtPrincipal.class)))
                .thenReturn(new StudentSkillsResponse(List.of("Java")));
        when(studentSkillsService.replaceSkills(any(JwtPrincipal.class), any(StudentSkillsRequest.class)))
                .thenReturn(new StudentSkillsResponse(List.of("Java", "Spring Boot")));

        mockMvc.perform(get("/api/students/me/skills")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[0]").value("Java"));
        mockMvc.perform(put("/api/students/me/skills")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"skills":["Java","Spring Boot"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skills[1]").value("Spring Boot"));

        mockMvc.perform(get("/api/students/me/skills")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/me/skills")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skills\":[]}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/skills"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyStudentsCanAccessTheirOwnDashboard() throws Exception {
        when(studentDashboardService.getDashboard(any(JwtPrincipal.class)))
                .thenReturn(new StudentDashboardResponse(
                        "Asha",
                        "Computer Science",
                        2026,
                        new BigDecimal("8.50"),
                        5,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        0,
                        BigDecimal.ZERO.setScale(2),
                        List.of(),
                        List.of(),
                        List.of(),
                        PlacementReadiness.NEEDS_IMPROVEMENT
                ));

        mockMvc.perform(get("/api/students/me/dashboard")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Asha"))
                .andExpect(jsonPath("$.placementReadiness").value("NEEDS_IMPROVEMENT"));
        mockMvc.perform(get("/api/students/me/dashboard")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/dashboard")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyStudentsCanAccessSkillRecommendations() throws Exception {
        when(studentSkillRecommendationService.getRecommendations(any(JwtPrincipal.class)))
                .thenReturn(new SkillRecommendationResponse(
                        2,
                        1,
                        List.of(new SkillRecommendation(
                                "Spring",
                                2,
                                SkillRecommendationPriority.MEDIUM,
                                List.of(new SkillRecommendationExampleJob(7L, "Backend Engineer", "Acme"))
                        ))
                ));

        mockMvc.perform(get("/api/students/me/skill-recommendations")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalOpenJobsAnalyzed").value(2))
                .andExpect(jsonPath("$.recommendations[0].skillName").value("Spring"))
                .andExpect(jsonPath("$.recommendations[0].priority").value("MEDIUM"))
                .andExpect(jsonPath("$.recommendations[0].exampleJobs[0].companyName").value("Acme"));
        mockMvc.perform(get("/api/students/me/skill-recommendations")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/skill-recommendations")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/skill-recommendations"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyStudentsCanAccessLearningRoadmap() throws Exception {
        when(studentLearningRoadmapService.getRoadmap(any(JwtPrincipal.class)))
                .thenReturn(new StudentLearningRoadmapResponse(
                        "Asha",
                        1,
                        14,
                        List.of(new LearningRoadmapItem(
                                "Spring Boot",
                                SkillRecommendationPriority.HIGH,
                                LearningLevel.INTERMEDIATE,
                                14,
                                "Build Java applications with Spring Boot.",
                                List.of("Create a Spring Boot application."),
                                List.of(new LearningResource(
                                        "Spring Guides",
                                        "https://spring.io/guides"
                                )),
                                LearningProgressStatus.NOT_STARTED
                        )),
                        0,
                        0,
                        1,
                        BigDecimal.ZERO.setScale(2)
                ));

        mockMvc.perform(get("/api/students/me/learning-roadmap")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Asha"))
                .andExpect(jsonPath("$.totalRecommendedSkills").value(1))
                .andExpect(jsonPath("$.totalEstimatedDurationDays").value(14))
                .andExpect(jsonPath("$.roadmap[0].skillName").value("Spring Boot"))
                .andExpect(jsonPath("$.roadmap[0].priority").value("HIGH"))
                .andExpect(jsonPath("$.roadmap[0].progressStatus").value("NOT_STARTED"))
                .andExpect(jsonPath("$.notStartedSkills").value(1))
                .andExpect(jsonPath("$.progressPercentage").value(0.00))
                .andExpect(jsonPath("$.roadmap[0].learningResources[0].url").value("https://spring.io/guides"));
        mockMvc.perform(get("/api/students/me/learning-roadmap")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/learning-roadmap")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/students/me/learning-roadmap"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyStudentsCanUpdateLearningRoadmapProgress() throws Exception {
        when(studentLearningProgressService.updateProgress(
                any(JwtPrincipal.class),
                any(LearningRoadmapProgressRequest.class)
        )).thenReturn(new LearningRoadmapProgressResponse("Python", LearningProgressStatus.IN_PROGRESS));

        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Python\",\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skillName").value("Python"))
                .andExpect(jsonPath("$.progressStatus").value("IN_PROGRESS"));
        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Python\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Python\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Python\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void placementAnalyticsAndHistoryEndpointsAreStudentOnly() throws Exception {
        when(studentPlacementAnalyticsService.getAnalytics(
                any(JwtPrincipal.class),
                nullable(String.class),
                nullable(String.class),
                nullable(String.class)
        )).thenReturn(new StudentPlacementAnalyticsResponse(
                "Asha",
                null,
                null,
                true,
                "Inclusive application submission date bounds.",
                AnalyticsInterval.MONTH,
                0,
                0,
                0,
                0,
                0,
                0,
                BigDecimal.ZERO.setScale(2),
                List.of(),
                new LearningProgressStatistics(0, 0, 0, 0, BigDecimal.ZERO.setScale(2)),
                new AnalyticsHistoryCoverage(false, false, "Legacy transitions are unavailable.")
        ));
        when(studentPlacementAnalyticsService.getApplicationHistory(
                any(JwtPrincipal.class),
                anyInt(),
                anyInt()
        )).thenReturn(new HistoryPageResponse<>(
                List.of(),
                0,
                20,
                0,
                0,
                false,
                false,
                true
        ));
        when(studentPlacementAnalyticsService.getLearningProgressHistory(
                any(JwtPrincipal.class),
                anyInt(),
                anyInt()
        )).thenReturn(new HistoryPageResponse<>(
                List.<StudentLearningProgressHistoryEntry>of(),
                0,
                20,
                0,
                0,
                false,
                false,
                true
        ));

        String studentToken = "Bearer " + tokenFor(UserRole.STUDENT);
        mockMvc.perform(get("/api/students/me/placement-analytics")
                        .header("Authorization", studentToken)
                        .queryParam("from", "2026-03-01")
                        .queryParam("to", "2026-03-31")
                        .queryParam("interval", "WEEK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shortlistingRate").value(0.00))
                .andExpect(jsonPath("$.historyCoverage.legacyApplicationStatusTransitionsAvailable").value(false));
        mockMvc.perform(get("/api/students/me/application-history")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0));
        mockMvc.perform(get("/api/students/me/learning-progress-history")
                        .header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legacyTransitionsMayBeMissing").value(true));

        for (UserRole role : List.of(UserRole.ADMIN, UserRole.COMPANY)) {
            String token = "Bearer " + tokenFor(role);
            mockMvc.perform(get("/api/students/me/placement-analytics")
                            .header("Authorization", token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/students/me/application-history")
                            .header("Authorization", token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/students/me/learning-progress-history")
                            .header("Authorization", token))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/students/me/placement-analytics"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students/me/application-history"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/students/me/learning-progress-history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void learningRoadmapProgressRejectsBlankSkillAndInvalidStatus() throws Exception {
        String studentToken = "Bearer " + tokenFor(UserRole.STUDENT);

        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"  \",\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Python\",\"status\":\"INVALID\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownLearningRoadmapSkillReturnsBadRequest() throws Exception {
        when(studentLearningProgressService.updateProgress(
                any(JwtPrincipal.class),
                any(LearningRoadmapProgressRequest.class)
        )).thenThrow(new InvalidLearningProgressException(
                "Skill is not currently recommended for this student"
        ));

        mockMvc.perform(put("/api/students/me/learning-roadmap/progress")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillName\":\"Unknown\",\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Skill is not currently recommended for this student"));
    }

    @Test
    void onlyStudentsCanAccessJobSkillMatching() throws Exception {
        when(jobSkillMatchService.analyze(eq(1L), any(JwtPrincipal.class)))
                .thenReturn(new JobSkillMatchResponse(
                        1L,
                        "Java Engineer",
                        2,
                        List.of("Java"),
                        List.of("Spring"),
                        1,
                        1,
                        new java.math.BigDecimal("50.00")
                ));

        mockMvc.perform(get("/api/jobs/1/skill-match")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(1))
                .andExpect(jsonPath("$.matchedSkills[0]").value("Java"))
                .andExpect(jsonPath("$.missingSkills[0]").value("Spring"))
                .andExpect(jsonPath("$.matchPercentage").value(50.00));

        mockMvc.perform(get("/api/jobs/1/skill-match")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/jobs/1/skill-match")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/jobs/1/skill-match"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentsCannotCreateOrDeleteStudentProfiles() throws Exception {
        String studentToken = tokenFor(UserRole.STUDENT);

        mockMvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentRequest()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/students/1")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyStudentsCanReadAndUpdateTheirOwnProfile() throws Exception {
        String studentToken = "Bearer " + tokenFor(UserRole.STUDENT);
        String profileUpdate = """
                {"fullName":"Updated Student","phone":"5551234567","branch":"Computer Science",
                 "graduationYear":2028,"cgpa":8.25,"targetRole":"Java Backend Developer"}
                """;

        mockMvc.perform(get("/api/students/me/profile").header("Authorization", studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("student@example.com"));
        mockMvc.perform(put("/api/students/me/profile")
                        .header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileUpdate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test Student"));

        for (UserRole role : List.of(UserRole.ADMIN, UserRole.COMPANY)) {
            String token = "Bearer " + tokenFor(role);
            mockMvc.perform(get("/api/students/me/profile").header("Authorization", token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put("/api/students/me/profile")
                            .header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(profileUpdate))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(get("/api/students/me/profile"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/students/me/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profileUpdate))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidStudentProfileUpdatesAreRejected() throws Exception {
        String token = "Bearer " + tokenFor(UserRole.STUDENT);

        mockMvc.perform(put("/api/students/me/profile")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"   ","graduationYear":2041,"cgpa":10.01}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/students/me/profile")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":"1234567890123456","branch":"This department name is far too long to fit"}
                                """))
                .andExpect(status().isBadRequest());
        mockMvc.perform(put("/api/students/me/profile")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetRole":"Unlisted Career"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminsRetainStudentProfileManagement() throws Exception {
        String adminToken = tokenFor(UserRole.ADMIN);

        mockMvc.perform(post("/api/students")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentRequest()))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/students/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(studentRequest()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/students/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void studentGetsSameNotFoundResponseForUnownedOrMissingProfile() throws Exception {
        when(studentService.getStudentById(eq(404L), any(JwtPrincipal.class)))
                .thenThrow(new StudentNotFoundException());

        mockMvc.perform(get("/api/students/404")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Student profile not found"));
    }

    @Test
    void otherRolesCannotAccessStudentApi() throws Exception {
        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidTokenReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/students").header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registrationAndLoginRemainPublic() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyAdminCanCreateCompanyUsers() throws Exception {
        String request = """
                {"fullName":"Test Company","email":"company@example.com","password":"plain-secret"}
                """;

        mockMvc.perform(post("/api/admin/company-users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized());

        for (UserRole role : List.of(UserRole.STUDENT, UserRole.COMPANY)) {
            mockMvc.perform(post("/api/admin/company-users")
                            .header("Authorization", "Bearer " + tokenFor(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(request))
                    .andExpect(status().isForbidden());
        }

        mockMvc.perform(post("/api/admin/company-users")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("COMPANY"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void healthEndpointRemainsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    @Test
    void actuatorManagementEndpointsAreRestrictedAndPasswordResetIsNotPublic() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/env")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/password-reset"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsConfiguredLocalOriginsAndHandlesJwtPreflight() throws Exception {
        MockHttpServletRequest preflight = new MockHttpServletRequest("OPTIONS", "/api/jobs");
        var cors = corsConfigurationSource.getCorsConfiguration(preflight);
        org.junit.jupiter.api.Assertions.assertNotNull(cors);
        List<String> allowedOrigins = List.of("http://localhost:5173", "http://localhost:5174");
        for (String origin : allowedOrigins) {
            org.junit.jupiter.api.Assertions.assertEquals(origin, cors.checkOrigin(origin));
        }
        org.junit.jupiter.api.Assertions.assertNull(cors.checkOrigin("http://evil.example"));
        org.junit.jupiter.api.Assertions.assertFalse(cors.getAllowCredentials());
        org.junit.jupiter.api.Assertions.assertNotNull(cors.checkHttpMethod(HttpMethod.GET));
        org.junit.jupiter.api.Assertions.assertNotNull(
                cors.checkHeaders(List.of("authorization", "content-type"))
        );

        for (String origin : allowedOrigins) {
            mockMvc.perform(get("/api/health").header("Origin", origin))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin));
        }

        mockMvc.perform(get("/api/health").header("Origin", "http://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));

        for (String origin : allowedOrigins) {
            mockMvc.perform(options("/api/jobs")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "GET")
                            .header("Access-Control-Request-Headers", "authorization,content-type"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin))
                    .andExpect(header().string(
                            "Access-Control-Allow-Methods",
                            org.hamcrest.Matchers.containsString("GET")))
                    .andExpect(header().string(
                            "Access-Control-Allow-Headers",
                            org.hamcrest.Matchers.containsString("authorization")));
        }

        mockMvc.perform(options("/api/jobs")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void boundedJobAndApplicationListingRoutesKeepRoleAuthorization() throws Exception {
        for (UserRole role : List.of(UserRole.STUDENT, UserRole.COMPANY, UserRole.ADMIN)) {
            String token = "Bearer " + tokenFor(role);
            mockMvc.perform(get("/api/jobs/page").header("Authorization", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(20));
            mockMvc.perform(get("/api/applications/page").header("Authorization", token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.content").isArray());
        }

        mockMvc.perform(get("/api/jobs/page"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/applications/page"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedUsersCannotViewCompanies() throws Exception {
        mockMvc.perform(get("/api/companies"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentsCanViewCompanies() throws Exception {
        mockMvc.perform(get("/api/companies")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/companies/1")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
    }

    @Test
    void studentsCannotModifyCompanies() throws Exception {
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminsCanCreateUpdateAndDeleteCompanies() throws Exception {
        String adminToken = tokenFor(UserRole.ADMIN);

        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyRequest()))
                .andExpect(status().isCreated());
        mockMvc.perform(put("/api/companies/1")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyRequest()))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/companies/1")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void companyValidationAndNotFoundUseExpectedStatuses() throws Exception {
        mockMvc.perform(post("/api/companies")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"companyName":"", "industry":"Technology", "website":"not-a-url"}
                                """))
                .andExpect(status().isBadRequest());

        when(companyService.getCompanyById(404L)).thenThrow(new CompanyNotFoundException(404L));
        mockMvc.perform(get("/api/companies/404")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUsersCannotReadJobs() throws Exception {
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentsCompaniesAndAdminsCanReadJobs() throws Exception {
        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/jobs/1")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/jobs/1")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isOk());
    }

    @Test
    void jobServiceDenialForUnassignedCompanyReturnsForbidden() throws Exception {
        when(jobService.searchJobs(
                isNull(), isNull(), isNull(), any(JwtPrincipal.class)))
                .thenThrow(new AccessDeniedException("No Company is assigned to this user"));

        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Access denied"));
    }

    @Test
    void studentsCannotWriteJobs() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobRequest()))
                .andExpect(status().isForbidden());
    }

    @Test
    void companyCanCreateJobWithoutClientCompanyId() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.COMPANY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobRequestWithoutCompanyId()))
                .andExpect(status().isCreated());
    }

    @Test
    void adminJobCreationStillRequiresCompanyId() throws Exception {
        when(jobService.createJob(any(JobRequest.class), any(JwtPrincipal.class)))
                .thenThrow(new InvalidJobRequestException("companyId: must not be null"));

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobRequestWithoutCompanyId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("companyId: must not be null"));
    }

    @Test
    void companyAndAdminCanCreateUpdateAndDeleteJobs() throws Exception {
        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            String token = tokenFor(role);
            mockMvc.perform(post("/api/jobs")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jobRequest()))
                    .andExpect(status().isCreated());
            mockMvc.perform(put("/api/jobs/1")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jobRequest()))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/jobs/1")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isNoContent());
        }
    }

    @Test
    void applicationEndpointsEnforceRoles() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":1}"))
                .andExpect(status().isCreated());

        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            mockMvc.perform(post("/api/applications")
                            .header("Authorization", "Bearer " + tokenFor(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"jobId\":1}"))
                    .andExpect(status().isForbidden());
        }

        for (UserRole role : List.of(UserRole.STUDENT, UserRole.COMPANY, UserRole.ADMIN)) {
            String token = tokenFor(role);
            mockMvc.perform(get("/api/applications")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/applications/1")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(patch("/api/applications/1/status")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\"}"))
                .andExpect(status().isOk());
        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            mockMvc.perform(patch("/api/applications/1/status")
                            .header("Authorization", "Bearer " + tokenFor(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"SHORTLISTED\"}"))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(patch("/api/applications/1/withdraw")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isOk());
        for (UserRole role : List.of(UserRole.COMPANY, UserRole.ADMIN)) {
            mockMvc.perform(patch("/api/applications/1/withdraw")
                            .header("Authorization", "Bearer " + tokenFor(role)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void onlyAdminCanAssignCompanyOwner() throws Exception {
        when(companyService.assignOwner(1L, 5L)).thenReturn(company());
        mockMvc.perform(put("/api/companies/1/owner")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":5}"))
                .andExpect(status().isOk());

        for (UserRole role : List.of(UserRole.STUDENT, UserRole.COMPANY)) {
            mockMvc.perform(put("/api/companies/1/owner")
                            .header("Authorization", "Bearer " + tokenFor(role))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"userId\":5}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void jobValidationAndMissingResourcesUseExpectedStatuses() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"", "companyId":1, "salaryMin":90000, "salaryMax":50000}
                                """))
                .andExpect(status().isBadRequest());

        when(jobService.getJobById(eq(404L), any(JwtPrincipal.class)))
                .thenThrow(new JobNotFoundException(404L));
        mockMvc.perform(get("/api/jobs/404")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT)))
                .andExpect(status().isNotFound());

        when(jobService.createJob(any(JobRequest.class), any(JwtPrincipal.class)))
                .thenThrow(new CompanyNotFoundException(404L));
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobRequest()))
                .andExpect(status().isNotFound());
    }

    private String tokenFor(UserRole role) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(42L);
        when(user.getEmail()).thenReturn("user@example.com");
        when(user.getRole()).thenReturn(role);
        return jwtTokenService.generateToken(user);
    }

    private Company company() {
        Company company = new Company();
        company.setId(1L);
        company.setCompanyName("Acme");
        company.setIndustry("Technology");
        company.setWebsite("https://acme.example");
        company.setLocation("Remote");
        company.setDescription("Example company");
        return company;
    }

    private Student student() {
        Student student = new Student();
        student.setId(1L);
        student.setFullName("Test Student");
        student.setEmail("student@example.com");
        return student;
    }

    private String studentRequest() {
        return """
                {"fullName":"Test Student","email":"student@example.com"}
                """;
    }

    private String companyRequest() {
        return """
                {
                  "companyName": "Acme",
                  "industry": "Technology",
                  "website": "https://acme.example",
                  "location": "Remote",
                  "description": "Example company"
                }
                """;
    }

    private Job job() {
        Job job = new Job();
        job.setId(1L);
        job.setTitle("Java Engineer");
        job.setCompany(company());
        job.setDescription("Build Java services");
        job.setLocation("Remote");
        job.setJobType(JobType.FULL_TIME);
        job.setMinimumCgpa(new BigDecimal("7.50"));
        job.setRequiredSkills("Java, Spring");
        job.setSalaryMin(new BigDecimal("50000.00"));
        job.setSalaryMax(new BigDecimal("90000.00"));
        job.setApplicationDeadline(LocalDate.now().plusDays(7));
        job.setStatus(JobStatus.OPEN);
        return job;
    }

    private ApplicationResponse applicationResponse() {
        return new ApplicationResponse(
                1L,
                2L,
                "Test Student",
                3L,
                "Java Engineer",
                4L,
                "Acme",
                ApplicationStatus.PENDING,
                null,
                null,
                com.smartplacement.jobapplication.ApplicationSource.INTERNAL,
                null,
                null,
                null,
                null
        );
    }

    private String jobRequest() {
        return """
                {
                  "title": "Java Engineer",
                  "companyId": 1,
                  "description": "Build Java services",
                  "location": "Remote",
                  "jobType": "FULL_TIME",
                  "minimumCgpa": 7.5,
                  "requiredSkills": "Java, Spring",
                  "salaryMin": 50000,
                  "salaryMax": 90000,
                  "applicationDeadline": "%s",
                  "status": "OPEN"
                }
                """.formatted(LocalDate.now().plusDays(7));
    }

    private String jobRequestWithoutCompanyId() {
        return """
                {
                  "title": "Java Engineer",
                  "description": "Build Java services",
                  "location": "Remote",
                  "jobType": "FULL_TIME",
                  "applicationDeadline": "%s",
                  "status": "OPEN"
                }
                """.formatted(LocalDate.now().plusDays(7));
    }
}
