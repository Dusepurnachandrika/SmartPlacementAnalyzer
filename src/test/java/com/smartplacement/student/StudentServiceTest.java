package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.times;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.User;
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
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void studentListIsScopedToAuthenticatedUser() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findByUser_Id(42L)).thenReturn(List.of(ownStudent));

        assertEquals(List.of(ownStudent), studentService.getAllStudents(studentPrincipal(42L)));

        verify(studentRepository).findByUser_Id(42L);
        verify(studentRepository, never()).findAll();
    }

    @Test
    void adminCanListAllStudentProfiles() {
        List<Student> students = List.of(student(5L, "student@example.com"));
        when(studentRepository.findAll()).thenReturn(students);

        assertSame(students, studentService.getAllStudents(adminPrincipal()));
    }

    @Test
    void studentLookupUsesBothProfileAndAuthenticatedUserIds() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findByIdAndUser_Id(5L, 42L)).thenReturn(Optional.of(ownStudent));

        assertSame(ownStudent, studentService.getStudentById(5L, studentPrincipal(42L)));

        verify(studentRepository).findByIdAndUser_Id(5L, 42L);
    }

    @Test
    void studentCannotDistinguishAnotherProfilesIdFromAMissingId() {
        when(studentRepository.findByIdAndUser_Id(5L, 42L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> studentService.getStudentById(5L, studentPrincipal(42L))
        );

        verify(studentRepository).findByIdAndUser_Id(5L, 42L);
        verify(studentRepository, never()).findById(5L);
    }

    @Test
    void studentWithInvalidUserIdCannotQueryUnlinkedLegacyProfiles() {
        assertThrows(
                AccessDeniedException.class,
                () -> studentService.getAllStudents(
                        new JwtPrincipal(null, "student@example.com", UserRole.STUDENT)
                )
        );

        verify(studentRepository, never()).findByUser_Id(any());
        verify(studentRepository, never()).findAll();
    }

    @Test
    void adminCanRetrieveAnyStudentById() {
        Student student = student(5L, "student@example.com");
        when(studentRepository.findById(5L)).thenReturn(Optional.of(student));

        assertSame(student, studentService.getStudentById(5L, adminPrincipal()));

        verify(studentRepository).findById(5L);
    }

    @Test
    void studentProfileReadUsesAuthenticatedAccountId() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(ownStudent));

        assertSame(ownStudent, studentService.getMyProfile(studentPrincipal(42L)));

        verify(studentRepository).findOneByUser_Id(42L);
    }

    @Test
    void studentUpdateUsesBothProfileAndAuthenticatedUserIds() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findByIdAndUser_Id(5L, 42L)).thenReturn(Optional.of(ownStudent));
        when(studentRepository.saveAndFlush(ownStudent)).thenReturn(ownStudent);

        Student updated = studentService.updateStudent(
                5L,
                request("Updated Name", "updated@example.com"),
                studentPrincipal(42L)
        );

        assertSame(ownStudent, updated);
        assertEquals("Updated Name", updated.getFullName());
        assertEquals("student@example.com", updated.getEmail());
        verify(studentRepository).findByIdAndUser_Id(5L, 42L);
        verify(studentRepository, never()).findById(5L);
        verify(studentRepository, never()).existsByEmailAndIdNot("updated@example.com", 5L);
    }

    @Test
    void studentProfileUpdateMergesProvidedFieldsAndPreservesProtectedAndOmittedFields() {
        Student ownStudent = student(5L, "student@example.com");
        User account = org.mockito.Mockito.mock(User.class);
        ownStudent.setUser(account);
        ownStudent.setPhone("5551234567");
        ownStudent.setBranch("Computer Science");
        ownStudent.setGraduationYear(2027);
        ownStudent.setCgpa(new BigDecimal("8.25"));
        ownStudent.setTargetRole("Java Backend Developer");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(ownStudent));
        when(studentRepository.saveAndFlush(ownStudent)).thenReturn(ownStudent);

        Student updated = studentService.updateMyProfile(
                studentPrincipal(42L),
                new StudentProfileUpdateRequest("  Updated Name  ", null, null, null, null)
        );

        assertSame(ownStudent, updated);
        assertEquals("Updated Name", updated.getFullName());
        assertEquals("student@example.com", updated.getEmail());
        assertEquals("5551234567", updated.getPhone());
        assertEquals("Computer Science", updated.getBranch());
        assertEquals(2027, updated.getGraduationYear());
        assertEquals(new BigDecimal("8.25"), updated.getCgpa());
        assertEquals("Java Backend Developer", updated.getTargetRole());
        assertSame(account, updated.getUser());
        verify(studentRepository).findOneByUser_Id(42L);
    }

    @Test
    void studentProfileUpdateCanChangeOptionalFieldsWithoutChangingEmail() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(ownStudent));
        when(studentRepository.saveAndFlush(ownStudent)).thenReturn(ownStudent);

        Student updated = studentService.updateMyProfile(
                studentPrincipal(42L),
                new StudentProfileUpdateRequest(
                        null,
                        " 5551234567 ",
                        " Computer Engineering ",
                        2028,
                        new BigDecimal("9.25")
                )
        );

        assertEquals("student@example.com", updated.getEmail());
        assertEquals("5551234567", updated.getPhone());
        assertEquals("Computer Engineering", updated.getBranch());
        assertEquals(2028, updated.getGraduationYear());
        assertEquals(new BigDecimal("9.25"), updated.getCgpa());
    }

    @Test
    void studentCanSelectTargetRoleWithoutOverwritingOtherProfileFields() {
        Student ownStudent = student(5L, "student@example.com");
        ownStudent.setBranch("Computer Science");
        ownStudent.setTargetRole("Java Backend Developer");
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(ownStudent));
        when(studentRepository.saveAndFlush(ownStudent)).thenReturn(ownStudent);

        Student updated = studentService.updateMyProfile(
                studentPrincipal(42L),
                new StudentProfileUpdateRequest(null, null, null, null, null, "Data Analyst")
        );

        assertEquals("Data Analyst", updated.getTargetRole());
        assertEquals("Computer Science", updated.getBranch());
        assertEquals("student@example.com", updated.getEmail());
    }

    @Test
    void onlyLinkedStudentCanReadOrUpdateOwnProfile() {
        assertThrows(
                AccessDeniedException.class,
                () -> studentService.getMyProfile(adminPrincipal())
        );
        assertThrows(
                AccessDeniedException.class,
                () -> studentService.updateMyProfile(
                        new JwtPrincipal(null, "student@example.com", UserRole.STUDENT),
                        new StudentProfileUpdateRequest("Updated", null, null, null, null)
                )
        );
        verify(studentRepository, never()).findOneByUser_Id(any());
    }

    @Test
    void studentCannotUpdateAnotherProfilesOwnProfileEndpoint() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> studentService.updateMyProfile(
                        studentPrincipal(42L),
                        new StudentProfileUpdateRequest("Updated", null, null, null, null)
                )
        );

        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void adminCanStillUpdateProfileEmailThroughExistingManagementEndpoint() {
        Student ownStudent = student(5L, "student@example.com");
        when(studentRepository.findById(5L)).thenReturn(Optional.of(ownStudent));
        when(studentRepository.saveAndFlush(ownStudent)).thenReturn(ownStudent);

        Student updated = studentService.updateStudent(
                5L,
                request("Updated Name", "updated@example.com"),
                adminPrincipal()
        );

        assertEquals("updated@example.com", updated.getEmail());
        verify(studentRepository).existsByEmailAndIdNot("updated@example.com", 5L);
    }

    @Test
    void studentCannotUpdateAnotherProfilesId() {
        when(studentRepository.findByIdAndUser_Id(5L, 42L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> studentService.updateStudent(
                        5L,
                        request("Updated Name", "updated@example.com"),
                        studentPrincipal(42L)
                )
        );

        verify(studentRepository, never()).save(any(Student.class));
    }

    @Test
    void duplicateStudentProfileEmailReturnsConflictWithoutSaving() {
        when(studentRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThrows(
                StudentEmailConflictException.class,
                () -> studentService.createStudent(request("New Student", "taken@example.com"))
        );

        verify(studentRepository, never()).saveAndFlush(any(Student.class));
    }

    @Test
    void concurrentStudentEmailConflictIsConvertedToSafeClientConflict() {
        when(studentRepository.existsByEmail("raced@example.com")).thenReturn(false, true);
        when(studentRepository.saveAndFlush(any(Student.class)))
                .thenThrow(new DataIntegrityViolationException("database constraint details"));

        StudentEmailConflictException exception = assertThrows(
                StudentEmailConflictException.class,
                () -> studentService.createStudent(request("New Student", "raced@example.com"))
        );

        org.junit.jupiter.api.Assertions.assertEquals(
                "Student profile email is already in use",
                exception.getMessage()
        );
        org.junit.jupiter.api.Assertions.assertFalse(exception.getMessage().contains("database"));
        verify(studentRepository, times(2)).existsByEmail("raced@example.com");
    }

    @Test
    void unrelatedPersistenceFailureIsNotMisreportedAsDuplicateEmail() {
        when(studentRepository.existsByEmail("new@example.com")).thenReturn(false, false);
        when(studentRepository.saveAndFlush(any(Student.class)))
                .thenThrow(new DataIntegrityViolationException("other constraint"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> studentService.createStudent(request("New Student", "new@example.com"))
        );
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }

    private JwtPrincipal adminPrincipal() {
        return new JwtPrincipal(99L, "admin@example.com", UserRole.ADMIN);
    }

    private Student student(Long id, String email) {
        Student student = new Student();
        student.setId(id);
        student.setFullName("Test Student");
        student.setEmail(email);
        return student;
    }

    private StudentRequest request(String fullName, String email) {
        return new StudentRequest(fullName, email, null, null, null, null);
    }
}
