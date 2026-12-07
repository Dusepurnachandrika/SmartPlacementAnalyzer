package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:student-learning-progress-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
class StudentLearningProgressRepositoryTest {

    @Autowired
    private StudentLearningProgressRepository progressRepository;

    @Autowired
    private StudentLearningProgressHistoryRepository progressHistoryRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persistsProgressStatusAndTimestamps() {
        Student student = studentRepository.saveAndFlush(student("progress@example.com"));
        StudentLearningProgress progress = progress(student, "Python", "python", LearningProgressStatus.IN_PROGRESS);

        StudentLearningProgress saved = progressRepository.saveAndFlush(progress);
        entityManager.clear();

        StudentLearningProgress reloaded = progressRepository
                .findByStudent_IdAndNormalizedSkillName(student.getId(), "python")
                .orElseThrow();

        assertEquals(saved.getId(), reloaded.getId());
        assertEquals(LearningProgressStatus.IN_PROGRESS, reloaded.getProgressStatus());
        assertNotNull(reloaded.getCreatedAt());
        assertNotNull(reloaded.getUpdatedAt());
        assertEquals(List.of(reloaded), progressRepository
                .findAllByStudent_IdAndNormalizedSkillNameIn(student.getId(), List.of("python")));
    }

    @Test
    void uniqueConstraintPreventsDuplicateNormalizedSkillForStudent() {
        Student student = studentRepository.saveAndFlush(student("duplicate@example.com"));
        progressRepository.saveAndFlush(
                progress(student, "Python", "python", LearningProgressStatus.NOT_STARTED)
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> progressRepository.saveAndFlush(
                        progress(student, "PYTHON", "python", LearningProgressStatus.COMPLETED)
                )
        );
    }

    @Test
    void foreignKeyRejectsProgressWithoutAStudent() {
        assertThrows(
                ConstraintViolationException.class,
                () -> entityManager.createNativeQuery("""
                                INSERT INTO student_learning_progress
                                    (student_id, skill_name, normalized_skill_name, progress_status, created_at, updated_at)
                                VALUES
                                    (-1, 'Python', 'python', 'IN_PROGRESS', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                                """)
                        .executeUpdate()
        );
    }

    @Test
    void progressHistoryRetainsMultipleEventsForTheSameNormalizedSkill() {
        Student student = studentRepository.saveAndFlush(student("history@example.com"));
        StudentLearningProgressHistory started = progressHistory(
                student,
                "Python",
                "python",
                null,
                LearningProgressStatus.IN_PROGRESS
        );
        started.setChangedAt(java.time.LocalDateTime.of(2026, 1, 1, 10, 0));
        progressHistoryRepository.save(started);

        StudentLearningProgressHistory completed = progressHistory(
                student,
                "Python",
                "python",
                LearningProgressStatus.IN_PROGRESS,
                LearningProgressStatus.COMPLETED
        );
        completed.setChangedAt(java.time.LocalDateTime.of(2026, 1, 2, 10, 0));
        progressHistoryRepository.save(completed);
        entityManager.flush();
        entityManager.clear();

        List<StudentLearningProgressHistory> history = progressHistoryRepository
                .findAllByStudent_IdAndNormalizedSkillNameOrderByChangedAtAscIdAsc(
                        student.getId(),
                        "python"
                );

        assertEquals(2, history.size());
        assertNull(history.getFirst().getFromStatus());
        assertEquals(LearningProgressStatus.IN_PROGRESS, history.getFirst().getToStatus());
        assertEquals(LearningProgressStatus.IN_PROGRESS, history.getLast().getFromStatus());
        assertEquals(LearningProgressStatus.COMPLETED, history.getLast().getToStatus());
        assertEquals(java.time.LocalDateTime.of(2026, 1, 2, 10, 0), history.getLast().getChangedAt());

        history.getLast().setToStatus(LearningProgressStatus.NOT_STARTED);
        entityManager.flush();
        entityManager.clear();

        assertEquals(
                LearningProgressStatus.COMPLETED,
                progressHistoryRepository
                        .findAllByStudent_IdAndNormalizedSkillNameOrderByChangedAtAscIdAsc(
                                student.getId(),
                                "python"
                        )
                        .getLast()
                        .getToStatus()
        );
    }

    @Test
    void progressHistoryPageIsStudentScopedAndOrderedNewestFirst() {
        Student student = studentRepository.saveAndFlush(student("history-owner@example.com"));
        Student otherStudent = studentRepository.saveAndFlush(student("history-other@example.com"));
        StudentLearningProgressHistory older = progressHistory(
                student,
                "Python",
                "python",
                null,
                LearningProgressStatus.IN_PROGRESS
        );
        older.setChangedAt(java.time.LocalDateTime.of(2026, 3, 1, 10, 0));
        progressHistoryRepository.save(older);
        StudentLearningProgressHistory newer = progressHistory(
                student,
                "Python",
                "python",
                LearningProgressStatus.IN_PROGRESS,
                LearningProgressStatus.COMPLETED
        );
        newer.setChangedAt(java.time.LocalDateTime.of(2026, 3, 2, 10, 0));
        progressHistoryRepository.save(newer);
        StudentLearningProgressHistory otherHistory = progressHistory(
                otherStudent,
                "Java",
                "java",
                null,
                LearningProgressStatus.IN_PROGRESS
        );
        otherHistory.setChangedAt(java.time.LocalDateTime.of(2026, 3, 3, 10, 0));
        progressHistoryRepository.save(otherHistory);
        entityManager.flush();
        entityManager.clear();

        Page<StudentLearningProgressHistory> page = progressHistoryRepository.findAllByStudent_Id(
                student.getId(),
                PageRequest.of(0, 1, Sort.by(Sort.Order.desc("changedAt"), Sort.Order.desc("id")))
        );

        assertEquals(2, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals(newer.getId(), page.getContent().getFirst().getId());
        assertEquals(student.getId(), page.getContent().getFirst().getStudent().getId());
    }

    private Student student(String email) {
        Student student = new Student();
        student.setFullName("Progress Student");
        student.setEmail(email);
        return student;
    }

    private StudentLearningProgress progress(
            Student student,
            String skillName,
            String normalizedSkillName,
            LearningProgressStatus status) {
        StudentLearningProgress progress = new StudentLearningProgress();
        progress.setStudent(student);
        progress.setSkillName(skillName);
        progress.setNormalizedSkillName(normalizedSkillName);
        progress.setProgressStatus(status);
        return progress;
    }

    private StudentLearningProgressHistory progressHistory(
            Student student,
            String skillName,
            String normalizedSkillName,
            LearningProgressStatus fromStatus,
            LearningProgressStatus toStatus) {
        StudentLearningProgressHistory history = new StudentLearningProgressHistory();
        history.setStudent(student);
        history.setSkillName(skillName);
        history.setNormalizedSkillName(normalizedSkillName);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        return history;
    }
}
