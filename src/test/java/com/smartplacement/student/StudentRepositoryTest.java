package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:student-repository-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
class StudentRepositoryTest {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private SkillRepository skillRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesLegacyProfileWithoutUser() {
        Student saved = studentRepository.saveAndFlush(student("legacy@example.com"));

        assertNull(saved.getUser());

        entityManager.clear();
        assertNull(studentRepository.findById(saved.getId()).orElseThrow().getUser());
    }

    @Test
    void persistsAndLoadsUserAssociation() {
        User user = user("account@example.com");
        entityManager.persist(user);
        entityManager.flush();

        Student student = student("profile@example.com");
        student.setUser(user);
        Student saved = studentRepository.saveAndFlush(student);

        entityManager.clear();
        Student reloaded = studentRepository.findById(saved.getId()).orElseThrow();

        assertEquals(user.getId(), reloaded.getUser().getId());
        assertEquals("account@example.com", reloaded.getUser().getEmail());
    }

    @Test
    void findsStudentUsingProfileIdAndAssociatedUserId() {
        User user = user("account@example.com");
        entityManager.persist(user);
        entityManager.flush();

        Student student = student("profile@example.com");
        student.setUser(user);
        Student saved = studentRepository.saveAndFlush(student);
        entityManager.clear();

        assertTrue(studentRepository.findByIdAndUser_Id(saved.getId(), user.getId()).isPresent());
        assertEquals(1, studentRepository.findByUser_Id(user.getId()).size());
        assertTrue(studentRepository.findByIdAndUser_Id(saved.getId(), user.getId() + 1).isEmpty());
    }

    @Test
    void uniqueConstraintPreventsSharingUserAcrossStudentProfiles() {
        User user = user("account@example.com");
        entityManager.persist(user);
        entityManager.flush();

        Student first = student("first@example.com");
        first.setUser(user);
        studentRepository.saveAndFlush(first);

        Student second = student("second@example.com");
        second.setUser(user);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> studentRepository.saveAndFlush(second)
        );
    }

    @Test
    void persistsStudentSkillAssociationsAndEnforcesSkillUniqueness() {
        Student student = student("skills@example.com");
        Skill java = skillRepository.saveAndFlush(new Skill("Java"));
        student.getSkills().add(java);
        Student saved = studentRepository.saveAndFlush(student);

        entityManager.clear();

        Student reloaded = studentRepository.findById(saved.getId()).orElseThrow();
        assertEquals(1, reloaded.getSkills().size());
        assertEquals("Java", reloaded.getSkills().iterator().next().getName());
        assertEquals("Java", skillRepository.findByNameIgnoreCase("java").orElseThrow().getName());

        assertThrows(
                ConstraintViolationException.class,
                () -> entityManager.createNativeQuery(
                                "INSERT INTO student_skills (student_id, skill_id) VALUES (?1, ?2)")
                        .setParameter(1, saved.getId())
                        .setParameter(2, java.getId())
                        .executeUpdate()
        );

        assertThrows(
                DataIntegrityViolationException.class,
                () -> skillRepository.saveAndFlush(new Skill("Java"))
        );
    }

    @Test
    void studentSkillsJoinTableRejectsUnknownStudentOrSkill() {
        Skill skill = skillRepository.saveAndFlush(new Skill("Spring"));

        assertThrows(
                ConstraintViolationException.class,
                () -> entityManager.createNativeQuery(
                                "INSERT INTO student_skills (student_id, skill_id) VALUES (-1, ?1)")
                        .setParameter(1, skill.getId())
                        .executeUpdate()
        );
    }

    private Student student(String email) {
        Student student = new Student();
        student.setFullName("Test Student");
        student.setEmail(email);
        return student;
    }

    private User user(String email) {
        User user;
        try {
            var constructor = User.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            user = constructor.newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not create User test fixture", exception);
        }
        user.setFullName("Test Account");
        user.setEmail(email);
        user.setPassword(new BCryptPasswordEncoder().encode("unit-test-password"));
        user.setRole(UserRole.STUDENT);
        return user;
    }
}
