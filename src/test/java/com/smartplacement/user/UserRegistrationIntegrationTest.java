package com.smartplacement.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import com.smartplacement.security.PasswordEncoderConfig;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user-registration-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
@Import({UserService.class, PasswordEncoderConfig.class})
class UserRegistrationIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    private StudentRepository studentRepository;

    @Test
    void registrationPersistsUserAndAssociatedStudentWithEncodedPassword() {
        User user = userService.registerStudent(
                "Test Student",
                "student@example.com",
                "plain-secret"
        );

        assertEquals(1, userRepository.count());
        assertEquals(1, studentRepository.count());

        Student student = studentRepository.findAll().getFirst();
        assertEquals("Test Student", user.getFullName());
        assertEquals("student@example.com", user.getEmail());
        assertEquals(UserRole.STUDENT, user.getRole());
        assertEquals(user.getId(), student.getUser().getId());
        assertEquals(user.getFullName(), student.getFullName());
        assertEquals(user.getEmail(), student.getEmail());
        assertTrue(passwordEncoder.matches("plain-secret", user.getPassword()));
        assertFalse(user.getPassword().equals("plain-secret"));
    }

    @Test
    void registrationPersistsEmailLongerThanThePreviousStudentColumnLimit() {
        String email = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(25) + ".com";
        assertTrue(email.length() > 150);

        User user = userService.registerStudent("Test Student", email, "plain-secret");

        assertEquals(email, userRepository.findByEmail(email).orElseThrow().getEmail());
        assertEquals(email, studentRepository.findAll().getFirst().getEmail());
    }

    @Test
    void duplicateEmailDoesNotCreateAnotherStudent() {
        userService.registerStudent("Test Student", "student@example.com", "plain-secret");

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> userService.registerStudent(
                        "Another Student",
                        "student@example.com",
                        "another-secret"
                )
        );

        assertEquals(1, userRepository.count());
        assertEquals(1, studentRepository.count());
    }

    @Test
    void registrationDoesNotLinkAnExistingLegacyStudentByEmail() {
        Student legacyStudent = new Student();
        legacyStudent.setFullName("Legacy Student");
        legacyStudent.setEmail("student@example.com");
        studentRepository.saveAndFlush(legacyStudent);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> userService.registerStudent(
                        "Test Student",
                        "student@example.com",
                        "plain-secret"
                )
        );

        assertEquals(0, userRepository.count());
        assertEquals(1, studentRepository.count());
        assertNull(studentRepository.findAll().getFirst().getUser());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedStudentSaveRollsBackUserCreation() {
        doThrow(new IllegalStateException("Student persistence failed"))
                .when(studentRepository)
                .save(any(Student.class));

        assertThrows(
                IllegalStateException.class,
                () -> userService.registerStudent(
                        "Test Student",
                        "student@example.com",
                        "plain-secret"
                )
        );

        assertFalse(userRepository.existsByEmail("student@example.com"));
        assertFalse(studentRepository.existsByEmail("student@example.com"));
    }
}
