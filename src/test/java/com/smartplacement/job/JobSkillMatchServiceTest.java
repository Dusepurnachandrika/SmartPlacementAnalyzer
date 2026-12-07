package com.smartplacement.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Skill;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentNotFoundException;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.UserRole;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class JobSkillMatchServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private JobSkillMatchService jobSkillMatchService;

    @Test
    void reportsFullMatch() {
        setUpMatch(11L, "Java, Spring Boot, MySQL", "Java", "Spring Boot", "MySQL");

        JobSkillMatchResponse result = analyze(11L, studentPrincipal(42L));

        assertEquals(11L, result.jobId());
        assertEquals("Java Engineer", result.jobTitle());
        assertEquals(3, result.totalRequiredSkills());
        assertEquals(List.of("Java", "Spring Boot", "MySQL"), result.matchedSkills());
        assertEquals(List.of(), result.missingSkills());
        assertEquals(3, result.matchedCount());
        assertEquals(0, result.missingCount());
        assertEquals(new BigDecimal("100.00"), result.matchPercentage());
    }

    @Test
    void reportsPartialMatchPercentage() {
        setUpMatch(12L, "Java, Spring, MySQL", "Java", "Spring");

        JobSkillMatchResponse result = analyze(12L, studentPrincipal(42L));

        assertEquals(List.of("Java", "Spring"), result.matchedSkills());
        assertEquals(List.of("MySQL"), result.missingSkills());
        assertEquals(2, result.matchedCount());
        assertEquals(1, result.missingCount());
        assertEquals(new BigDecimal("66.67"), result.matchPercentage());
    }

    @Test
    void reportsNoMatch() {
        setUpMatch(13L, "Java, Kotlin", "Python");

        JobSkillMatchResponse result = analyze(13L, studentPrincipal(42L));

        assertEquals(List.of(), result.matchedSkills());
        assertEquals(List.of("Java", "Kotlin"), result.missingSkills());
        assertEquals(BigDecimal.ZERO.setScale(2), result.matchPercentage());
    }

    @Test
    void comparesCaseInsensitivelyAndTrimsWhitespace() {
        setUpMatch(14L, "  sPrInG Boot , MySQL  ", " spring boot ", "MYSQL");

        JobSkillMatchResponse result = analyze(14L, studentPrincipal(42L));

        assertEquals(List.of("sPrInG Boot", "MySQL"), result.matchedSkills());
        assertEquals(List.of(), result.missingSkills());
        assertEquals(new BigDecimal("100.00"), result.matchPercentage());
    }

    @Test
    void doesNotMatchSkillNamesAsSubstrings() {
        setUpMatch(15L, "Java", "JavaScript");

        JobSkillMatchResponse result = analyze(15L, studentPrincipal(42L));

        assertEquals(List.of(), result.matchedSkills());
        assertEquals(List.of("Java"), result.missingSkills());
        assertEquals(0, result.matchedCount());
    }

    @Test
    void handlesJobsWithNullOrBlankRequiredSkills() {
        Student student = studentWithSkills("Java");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        when(jobRepository.findById(16L)).thenReturn(Optional.of(job(16L, null)));
        when(jobRepository.findById(17L)).thenReturn(Optional.of(job(17L, " ,  , ")));

        JobSkillMatchResponse nullSkills = analyze(16L, studentPrincipal(42L));
        JobSkillMatchResponse blankSkills = analyze(17L, studentPrincipal(42L));

        assertNoRequiredSkills(nullSkills);
        assertNoRequiredSkills(blankSkills);
    }

    @Test
    void reportsAllRequiredSkillsMissingWhenStudentHasNoSavedSkills() {
        setUpMatch(18L, "Java, Spring", new String[0]);

        JobSkillMatchResponse result = analyze(18L, studentPrincipal(42L));

        assertEquals(List.of(), result.matchedSkills());
        assertEquals(List.of("Java", "Spring"), result.missingSkills());
        assertEquals(0, result.matchedCount());
        assertEquals(2, result.missingCount());
        assertEquals(BigDecimal.ZERO.setScale(2), result.matchPercentage());
    }

    @Test
    void nonexistentJobUsesTheExistingNotFoundException() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(new Student()));
        when(jobRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(
                JobNotFoundException.class,
                () -> analyze(404L, studentPrincipal(42L))
        );
    }

    @Test
    void studentWithoutLinkedProfileUsesTheExistingNotFoundException() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> analyze(11L, studentPrincipal(42L))
        );

        verify(jobRepository, never()).findById(11L);
    }

    @Test
    void rejectsAdminAndCompanyPrincipals() {
        JwtPrincipal admin = new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
        JwtPrincipal company = new JwtPrincipal(2L, "company@example.com", UserRole.COMPANY);

        assertThrows(AccessDeniedException.class, () -> analyze(11L, admin));
        assertThrows(AccessDeniedException.class, () -> analyze(11L, company));

        verify(studentRepository, never()).findOneByUser_Id(org.mockito.ArgumentMatchers.anyLong());
        verify(jobRepository, never()).findById(org.mockito.ArgumentMatchers.anyLong());
    }

    private void setUpMatch(Long jobId, String requiredSkills, String... studentSkills) {
        when(studentRepository.findOneByUser_Id(42L))
                .thenReturn(Optional.of(studentWithSkills(studentSkills)));
        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job(jobId, requiredSkills)));
    }

    private JobSkillMatchResponse analyze(Long jobId, JwtPrincipal principal) {
        return jobSkillMatchService.analyze(jobId, principal);
    }

    private Student studentWithSkills(String... skills) {
        Student student = new Student();
        for (String skill : skills) {
            student.getSkills().add(new Skill(skill));
        }
        return student;
    }

    private Job job(Long id, String requiredSkills) {
        Job job = new Job();
        job.setId(id);
        job.setTitle("Java Engineer");
        job.setRequiredSkills(requiredSkills);
        return job;
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }

    private void assertNoRequiredSkills(JobSkillMatchResponse result) {
        assertEquals(0, result.totalRequiredSkills());
        assertEquals(List.of(), result.matchedSkills());
        assertEquals(List.of(), result.missingSkills());
        assertEquals(0, result.matchedCount());
        assertEquals(0, result.missingCount());
        assertEquals(BigDecimal.ZERO.setScale(2), result.matchPercentage());
    }
}
