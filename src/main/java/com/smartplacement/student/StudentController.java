
package com.smartplacement.student;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.smartplacement.security.JwtPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final StudentSkillsService studentSkillsService;
    private final StudentDashboardService studentDashboardService;
    private final StudentSkillRecommendationService studentSkillRecommendationService;
    private final StudentLearningRoadmapService studentLearningRoadmapService;
    private final StudentLearningProgressService studentLearningProgressService;
    private final StudentPlacementAnalyticsService studentPlacementAnalyticsService;

    public StudentController(
            StudentService studentService,
            StudentSkillsService studentSkillsService,
            StudentDashboardService studentDashboardService,
            StudentSkillRecommendationService studentSkillRecommendationService,
            StudentLearningRoadmapService studentLearningRoadmapService,
            StudentLearningProgressService studentLearningProgressService,
            StudentPlacementAnalyticsService studentPlacementAnalyticsService) {
        this.studentService = studentService;
        this.studentSkillsService = studentSkillsService;
        this.studentDashboardService = studentDashboardService;
        this.studentSkillRecommendationService = studentSkillRecommendationService;
        this.studentLearningRoadmapService = studentLearningRoadmapService;
        this.studentLearningProgressService = studentLearningProgressService;
        this.studentPlacementAnalyticsService = studentPlacementAnalyticsService;
    }

    @GetMapping("/me/skills")
    public StudentSkillsResponse getMySkills(@AuthenticationPrincipal JwtPrincipal principal) {
        return studentSkillsService.getSkills(principal);
    }

    @PutMapping("/me/skills")
    public StudentSkillsResponse replaceMySkills(
            @Valid @RequestBody StudentSkillsRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentSkillsService.replaceSkills(principal, request);
    }

    @GetMapping("/me/dashboard")
    public StudentDashboardResponse getMyDashboard(@AuthenticationPrincipal JwtPrincipal principal) {
        return studentDashboardService.getDashboard(principal);
    }

    @GetMapping("/me/profile")
    public StudentResponse getMyProfile(@AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(studentService.getMyProfile(principal));
    }

    @PutMapping("/me/profile")
    public StudentResponse updateMyProfile(
            @Valid @RequestBody StudentProfileUpdateRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(studentService.updateMyProfile(principal, request));
    }

    @GetMapping("/me/skill-recommendations")
    public SkillRecommendationResponse getMySkillRecommendations(
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentSkillRecommendationService.getRecommendations(principal);
    }

    @GetMapping("/me/learning-roadmap")
    public StudentLearningRoadmapResponse getMyLearningRoadmap(
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentLearningRoadmapService.getRoadmap(principal);
    }

    @PutMapping("/me/learning-roadmap/progress")
    public LearningRoadmapProgressResponse updateMyLearningRoadmapProgress(
            @Valid @RequestBody LearningRoadmapProgressRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentLearningProgressService.updateProgress(principal, request);
    }

    @GetMapping("/me/placement-analytics")
    public StudentPlacementAnalyticsResponse getMyPlacementAnalytics(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String interval,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentPlacementAnalyticsService.getAnalytics(principal, from, to, interval);
    }

    @GetMapping("/me/application-history")
    public HistoryPageResponse<StudentApplicationHistoryEntry> getMyApplicationHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentPlacementAnalyticsService.getApplicationHistory(principal, page, size);
    }

    @GetMapping("/me/learning-progress-history")
    public HistoryPageResponse<StudentLearningProgressHistoryEntry> getMyLearningProgressHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return studentPlacementAnalyticsService.getLearningProgressHistory(principal, page, size);
    }

    @GetMapping
    public List<StudentResponse> getAllStudents(@AuthenticationPrincipal JwtPrincipal principal) {
        return studentService.getAllStudents(principal).stream()
                .map(this::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public StudentResponse getStudentById(
            @PathVariable Long id,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(studentService.getStudentById(id, principal));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse createStudent(@Valid @RequestBody StudentRequest request) {
        return toResponse(studentService.createStudent(request));
    }

    @PutMapping("/{id}")
    public StudentResponse updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody StudentRequest request,
            @AuthenticationPrincipal JwtPrincipal principal) {
        return toResponse(studentService.updateStudent(id, request, principal));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
    }

    private StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getFullName(),
                student.getEmail(),
                student.getPhone(),
                student.getBranch(),
                student.getGraduationYear(),
                student.getCgpa(),
                student.getTargetRole()
        );
    }
}