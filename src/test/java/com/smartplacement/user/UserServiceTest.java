package com.smartplacement.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.auth.InvalidCredentialsException;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Test
    void registrationCreatesStudentProfileWithEncodedPassword() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User createdUser = service.registerStudent("Test Student", "student@example.com", "plain-secret");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        ArgumentCaptor<Student> studentCaptor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(studentCaptor.capture());

        String storedPassword = userCaptor.getValue().getPassword();
        assertNotEquals("plain-secret", storedPassword);
        assertTrue(passwordEncoder.matches("plain-secret", storedPassword));
        assertEquals(UserRole.STUDENT, userCaptor.getValue().getRole());
        assertSame(createdUser, userCaptor.getValue());
        assertEquals("Test Student", studentCaptor.getValue().getFullName());
        assertEquals("student@example.com", studentCaptor.getValue().getEmail());
        assertSame(createdUser, studentCaptor.getValue().getUser());
    }

    @Test
    void adminProvisioningCreatesCompanyUserWithEncodedPasswordAndNoStudentProfile() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);
        when(userRepository.existsByEmail("company@example.com")).thenReturn(false);
        when(studentRepository.existsByEmail("company@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User createdUser = service.createCompanyUser(
                "Test Company",
                "company@example.com",
                "plain-secret");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals(UserRole.COMPANY, savedUser.getRole());
        assertNotEquals("plain-secret", savedUser.getPassword());
        assertTrue(passwordEncoder.matches("plain-secret", savedUser.getPassword()));
        assertSame(createdUser, savedUser);
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void companyUserProvisioningRejectsExistingUserOrStudentEmail() {
        UserService service = new UserService(userRepository, studentRepository, new BCryptPasswordEncoder());
        when(userRepository.existsByEmail("company@example.com")).thenReturn(false);
        when(studentRepository.existsByEmail("company@example.com")).thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> service.createCompanyUser("Test Company", "company@example.com", "plain-secret"));

        verify(userRepository, never()).save(any(User.class));
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void registerStudentRejectsExistingEmail() {
        UserService service = new UserService(userRepository, studentRepository, new BCryptPasswordEncoder());
        when(userRepository.existsByEmail("student@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> service.registerStudent("Test Student", "student@example.com", "plain-secret"));

        verify(userRepository, never()).save(any(User.class));
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void registerStudentDoesNotLinkOrReplaceAnExistingLegacyProfileByEmail() {
        UserService service = new UserService(userRepository, studentRepository, new BCryptPasswordEncoder());
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(studentRepository.existsByEmail("student@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyRegisteredException.class,
                () -> service.registerStudent("Test Student", "student@example.com", "plain-secret"));

        verify(userRepository, never()).save(any(User.class));
        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void authenticateAcceptsCorrectPassword() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        User storedUser = new User();
        storedUser.setEmail("student@example.com");
        storedUser.setPassword(passwordEncoder.encode("plain-secret"));
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(storedUser));
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);

        assertEquals(storedUser, service.authenticate("student@example.com", "plain-secret"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "COMPANY"})
    void authenticateAcceptsAdminAndCompanyUsers(UserRole role) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        User storedUser = new User();
        storedUser.setEmail("account@example.com");
        storedUser.setPassword(passwordEncoder.encode("plain-secret"));
        storedUser.setRole(role);
        when(userRepository.findByEmail("account@example.com")).thenReturn(Optional.of(storedUser));
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);

        assertEquals(role, service.authenticate("account@example.com", "plain-secret").getRole());
    }

    @Test
    void authenticateRejectsWrongPassword() {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        User storedUser = new User();
        storedUser.setEmail("student@example.com");
        storedUser.setPassword(passwordEncoder.encode("plain-secret"));
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(storedUser));
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);

        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("student@example.com", "wrong-secret"));
    }

    @Test
    void authenticateRejectsUnknownEmail() {
        UserService service = new UserService(userRepository, studentRepository, new BCryptPasswordEncoder());
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("missing@example.com", "plain-secret"));
    }

    @Test
    void authenticateChecksPasswordHashForUnknownEmail() {
        PasswordEncoder passwordEncoder = org.mockito.Mockito.mock(PasswordEncoder.class);
        when(passwordEncoder.encode(any(String.class))).thenReturn("dummy-hash");
        when(passwordEncoder.matches("plain-secret", "dummy-hash")).thenReturn(false);
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        UserService service = new UserService(userRepository, studentRepository, passwordEncoder);

        assertThrows(InvalidCredentialsException.class,
                () -> service.authenticate("missing@example.com", "plain-secret"));

        verify(passwordEncoder).matches("plain-secret", "dummy-hash");
    }
}
