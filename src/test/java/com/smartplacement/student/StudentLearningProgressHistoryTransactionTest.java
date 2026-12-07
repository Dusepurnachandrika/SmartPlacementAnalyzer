package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:student-learning-history-transaction-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
@Import(StudentLearningProgressService.class)
class StudentLearningProgressHistoryTransactionTest {

    @Autowired
    private StudentLearningProgressService progressService;

    @Autowired
    private StudentLearningProgressRepository progressRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private StudentSkillRecommendationService recommendationService;

    @MockitoBean
    private StudentLearningProgressHistoryRepository progressHistoryRepository;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void firstProgressInsertRollsBackWhenHistoryPersistenceFails() {
        User user = persistStudentUser();
        Student student = persistStudent(user);
        JwtPrincipal principal = principal(user);
        prepareRecommendedPython(principal, student);
        when(progressHistoryRepository.save(any(StudentLearningProgressHistory.class)))
                .thenThrow(new DataIntegrityViolationException("history insert failed"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> progressService.updateProgress(
                        principal,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.IN_PROGRESS)
                )
        );

        assertEquals(
                java.util.Optional.empty(),
                progressRepository.findByStudent_IdAndNormalizedSkillName(student.getId(), "python")
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void progressUpdateRollsBackWhenHistoryPersistenceFails() {
        User user = persistStudentUser();
        Student student = persistStudent(user);
        JwtPrincipal principal = principal(user);
        prepareRecommendedPython(principal, student);
        StudentLearningProgress current = new StudentLearningProgress();
        current.setStudent(student);
        current.setSkillName("Python");
        current.setNormalizedSkillName("python");
        current.setProgressStatus(LearningProgressStatus.NOT_STARTED);
        current = progressRepository.saveAndFlush(current);
        when(progressHistoryRepository.save(any(StudentLearningProgressHistory.class)))
                .thenThrow(new DataIntegrityViolationException("history insert failed"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> progressService.updateProgress(
                        principal,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.COMPLETED)
                )
        );

        assertEquals(
                LearningProgressStatus.NOT_STARTED,
                progressRepository.findByStudent_IdAndNormalizedSkillName(student.getId(), "python")
                        .orElseThrow()
                        .getProgressStatus()
        );
    }

    private void prepareRecommendedPython(JwtPrincipal principal, Student student) {
        when(recommendationService.getRecommendationSnapshot(principal))
                .thenReturn(new StudentSkillRecommendationSnapshot(
                        student.getId(),
                        student.getFullName(),
                        new SkillRecommendationResponse(
                                1,
                                1,
                                List.of(new SkillRecommendation(
                                        "Python",
                                        1,
                                        SkillRecommendationPriority.LOW,
                                        List.of()
                                ))
                        )
                ));
    }

    private User persistStudentUser() {
        User user;
        try {
            Constructor<User> constructor = User.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            user = constructor.newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException
                 | InvocationTargetException exception) {
            throw new AssertionError("Could not create test User entity", exception);
        }
        user.setFullName("Progress Student");
        user.setEmail("progress-" + System.nanoTime() + "@example.com");
        user.setPassword("not-a-real-password-hash");
        user.setRole(UserRole.STUDENT);
        return userRepository.saveAndFlush(user);
    }

    private Student persistStudent(User user) {
        Student student = new Student();
        student.setFullName(user.getFullName());
        student.setEmail(user.getEmail());
        student.setUser(user);
        return studentRepository.saveAndFlush(student);
    }

    private JwtPrincipal principal(User user) {
        return new JwtPrincipal(user.getId(), user.getEmail(), UserRole.STUDENT);
    }
}
