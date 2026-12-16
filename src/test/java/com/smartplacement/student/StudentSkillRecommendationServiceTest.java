package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobSkillMatchService;
import com.smartplacement.job.JobStatus;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class StudentSkillRecommendationServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private JobRepository jobRepository;

    private StudentSkillRecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        JobSkillMatchService matchService = new JobSkillMatchService(jobRepository, studentRepository);
        recommendationService = new StudentSkillRecommendationService(
                studentRepository,
                jobRepository,
                matchService
        );
    }

    @Test
    void aggregatesMissingSkillsWithPrioritySortingAndAtMostThreeExamples() {
        Student student = student(5L, "Java");
        List<Job> openJobs = new ArrayList<>();
        for (long id = 1; id <= 6; id++) {
            String requiredSkills = id == 1 ? " PYTHON, Python, Java " : "pYtHoN, Java";
            openJobs.add(job(id, "Python role " + id, requiredSkills, "Company " + id));
        }
        for (long id = 7; id <= 9; id++) {
            openJobs.add(job(id, "Docker role " + id, "docker, DOCKER", "Company " + id));
        }
        openJobs.add(job(10L, "React role 10", "React", "Company 10"));
        openJobs.add(job(11L, "React role 11", "REACT", "Company 11"));
        openJobs.add(job(12L, "Rust role 12", "Rust", "Company 12"));
        openJobs.add(job(13L, "Rust role 13", "RUST", "Company 13"));
        openJobs.add(job(14L, "Kotlin role", "Kotlin", null));
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        when(jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN)).thenReturn(openJobs);

        SkillRecommendationResponse response = recommendationService.getRecommendations(studentPrincipal(42L));

        assertEquals(14, response.totalOpenJobsAnalyzed());
        assertEquals(5, response.totalRecommendations());
        assertEquals(List.of("PYTHON", "docker", "React", "Rust", "Kotlin"), response.recommendations().stream()
                .map(SkillRecommendation::skillName)
                .toList());
        assertEquals(List.of(6, 3, 2, 2, 1), response.recommendations().stream()
                .map(SkillRecommendation::numberOfOpenJobsRequiringIt)
                .toList());
        assertEquals(List.of(
                SkillRecommendationPriority.HIGH,
                SkillRecommendationPriority.MEDIUM,
                SkillRecommendationPriority.MEDIUM,
                SkillRecommendationPriority.MEDIUM,
                SkillRecommendationPriority.LOW
        ), response.recommendations().stream()
                .map(SkillRecommendation::priority)
                .toList());

        SkillRecommendation python = response.recommendations().getFirst();
        assertEquals(List.of(1L, 2L, 3L), python.exampleJobs().stream()
                .map(SkillRecommendationExampleJob::jobId)
                .toList());
        assertEquals(3, python.exampleJobs().size());
        SkillRecommendation kotlin = response.recommendations().getLast();
        assertEquals(1, kotlin.exampleJobs().size());
        assertEquals(null, kotlin.exampleJobs().getFirst().companyName());
    }

    @Test
    void recommendsEveryRequiredSkillWhenStudentHasNoSavedSkills() {
        Student student = student(6L);
        when(studentRepository.findOneByUser_Id(43L)).thenReturn(Optional.of(student));
        when(jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN))
                .thenReturn(List.of(job(20L, "General role", "Go, Java", "Acme")));

        SkillRecommendationResponse response = recommendationService.getRecommendations(studentPrincipal(43L));

        assertEquals(List.of("Go", "Java"), response.recommendations().stream()
                .map(SkillRecommendation::skillName)
                .toList());
        assertEquals(List.of(1, 1), response.recommendations().stream()
                .map(SkillRecommendation::numberOfOpenJobsRequiringIt)
                .toList());
    }

    @Test
    void returnsNoRecommendationsWhenStudentAlreadyHasAllRequiredSkills() {
        Student student = student(7L, "Java", "SQL");
        when(studentRepository.findOneByUser_Id(44L)).thenReturn(Optional.of(student));
        when(jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN))
                .thenReturn(List.of(job(21L, "Data role", " java, SQL, JAVA ", "Acme")));

        SkillRecommendationResponse response = recommendationService.getRecommendations(studentPrincipal(44L));

        assertEquals(1, response.totalOpenJobsAnalyzed());
        assertEquals(0, response.totalRecommendations());
        assertEquals(List.of(), response.recommendations());
    }

    @Test
    void handlesNoOpenJobsAndJobsWithEmptyRequiredSkills() {
        Student student = student(8L, "Java");
        when(studentRepository.findOneByUser_Id(45L)).thenReturn(Optional.of(student));
        when(jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN)).thenReturn(List.of());

        SkillRecommendationResponse noJobs = recommendationService.getRecommendations(studentPrincipal(45L));
        assertEquals(0, noJobs.totalOpenJobsAnalyzed());
        assertEquals(0, noJobs.totalRecommendations());

        when(jobRepository.findAllByStatusOrderByIdAsc(JobStatus.OPEN)).thenReturn(List.of(
                job(22L, "No skills", null, "Acme"),
                job(23L, "Blank skills", " ,  , ", "Globex")
        ));
        SkillRecommendationResponse emptyRequirements =
                recommendationService.getRecommendations(studentPrincipal(45L));
        assertEquals(2, emptyRequirements.totalOpenJobsAnalyzed());
        assertEquals(0, emptyRequirements.totalRecommendations());
    }

    @Test
    void learningProfileSnapshotIncludesRoleAndSkillsWithoutReadingCompanyJobs() {
        Student student = student(9L, "Java", "SQL");
        student.setFullName("Mina");
        student.setTargetRole("Java Backend Developer");
        when(studentRepository.findOneByUser_Id(47L)).thenReturn(Optional.of(student));

        StudentLearningProfileSnapshot snapshot =
                recommendationService.getLearningProfileSnapshot(studentPrincipal(47L));

        assertEquals(9L, snapshot.studentId());
        assertEquals("Mina", snapshot.studentName());
        assertEquals("Java Backend Developer", snapshot.targetRole());
        assertEquals(List.of("Java", "SQL"), snapshot.skills());
        verify(jobRepository, never()).findAllByStatusOrderByIdAsc(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void missingStudentProfileUsesTheExistingNotFoundError() {
        when(studentRepository.findOneByUser_Id(46L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> recommendationService.getRecommendations(studentPrincipal(46L))
        );
        assertThrows(
                StudentNotFoundException.class,
                () -> recommendationService.getRecommendationSnapshot(studentPrincipal(46L))
        );
        assertThrows(
                StudentNotFoundException.class,
                () -> recommendationService.getLearningProfileSnapshot(studentPrincipal(46L))
        );

        verify(jobRepository, never()).findAllByStatusOrderByIdAsc(JobStatus.OPEN);
    }

    @Test
    void rejectsAdminAndCompanyPrincipalsBeforeLoadingData() {
        JwtPrincipal admin = new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
        JwtPrincipal company = new JwtPrincipal(2L, "company@example.com", UserRole.COMPANY);

        assertThrows(AccessDeniedException.class, () -> recommendationService.getRecommendations(admin));
        assertThrows(AccessDeniedException.class, () -> recommendationService.getRecommendations(company));
        assertThrows(AccessDeniedException.class, () -> recommendationService.getRecommendationSnapshot(admin));
        assertThrows(AccessDeniedException.class, () -> recommendationService.getRecommendationSnapshot(company));
        assertThrows(AccessDeniedException.class, () -> recommendationService.getLearningProfileSnapshot(admin));
        assertThrows(AccessDeniedException.class, () -> recommendationService.getLearningProfileSnapshot(company));

        verify(studentRepository, never()).findOneByUser_Id(org.mockito.ArgumentMatchers.anyLong());
        verify(jobRepository, never()).findAllByStatusOrderByIdAsc(org.mockito.ArgumentMatchers.any());
    }

    private Student student(Long id, String... skills) {
        Student student = new Student();
        student.setId(id);
        for (String skill : skills) {
            student.getSkills().add(new Skill(skill));
        }
        return student;
    }

    private Job job(Long id, String title, String requiredSkills, String companyName) {
        Job job = new Job();
        job.setId(id);
        job.setTitle(title);
        job.setRequiredSkills(requiredSkills);
        if (companyName != null) {
            Company company = new Company();
            company.setCompanyName(companyName);
            job.setCompany(company);
        }
        return job;
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }
}
