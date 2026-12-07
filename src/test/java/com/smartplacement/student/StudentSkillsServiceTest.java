package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.UserRole;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class StudentSkillsServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillCatalogService skillCatalogService;

    @InjectMocks
    private StudentSkillsService studentSkillsService;

    @Test
    void addsAndReturnsTrimmedUniqueSkills() {
        Student student = student();
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        Skill java = skill("Java", 1L);
        Skill spring = skill("Spring", 2L);
        when(skillCatalogService.getOrCreate("Java")).thenReturn(java);
        when(skillRepository.getReferenceById(1L)).thenReturn(java);
        when(skillCatalogService.getOrCreate("Spring")).thenReturn(spring);
        when(skillRepository.getReferenceById(2L)).thenReturn(spring);

        StudentSkillsResponse result = studentSkillsService.replaceSkills(
                studentPrincipal(42L),
                new StudentSkillsRequest(List.of(" Java ", "java", " Spring "))
        );

        assertEquals(List.of("Java", "Spring"), result.skills());
        assertEquals(2, student.getSkills().size());
        verify(skillCatalogService).getOrCreate("Java");
        verify(skillCatalogService).getOrCreate("Spring");
    }

    @Test
    void replacesExistingSkillsRatherThanAppending() {
        Student student = student();
        student.getSkills().add(skill("Java", 1L));
        Skill spring = skill("Spring", 2L);
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        when(skillCatalogService.getOrCreate("Spring")).thenReturn(spring);
        when(skillRepository.getReferenceById(2L)).thenReturn(spring);

        assertEquals(
                List.of("Spring"),
                studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(List.of("Spring"))
                ).skills()
        );
        assertEquals(1, student.getSkills().size());
        assertEquals("Spring", student.getSkills().iterator().next().getName());
    }

    @Test
    void retrievesOnlySkillsForAuthenticatedStudent() {
        Student student = student();
        student.getSkills().add(new Skill("Java"));
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));

        assertEquals(List.of("Java"), studentSkillsService.getSkills(studentPrincipal(42L)).skills());

        verify(studentRepository).findOneByUser_Id(42L);
    }

    @Test
    void emptyListClearsSkills() {
        Student student = student();
        student.getSkills().add(new Skill("Java"));
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));

        assertEquals(
                List.of(),
                studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(List.of())
                ).skills()
        );
        assertEquals(0, student.getSkills().size());
        verify(skillCatalogService, never()).getOrCreate(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void concurrentSkillCreationReusesTheCommittedCatalogRecord() {
        Student student = student();
        Skill skill = skill("Java", 1L);
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student));
        ConstraintViolationException violation = new ConstraintViolationException(
                "duplicate skill",
                null,
                "uk_skills_name"
        );
        when(skillCatalogService.getOrCreate("Java"))
                .thenThrow(new DataIntegrityViolationException("duplicate skill", violation));
        when(skillCatalogService.findByName("Java")).thenReturn(Optional.of(skill));
        when(skillRepository.getReferenceById(1L)).thenReturn(skill);

        assertEquals(
                List.of("Java"),
                studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(List.of("Java"))
                ).skills()
        );
        verify(skillCatalogService).findByName("Java");
    }

    @Test
    void rejectsBlankAndOversizedSkillNames() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student()));

        assertThrows(
                InvalidStudentSkillsException.class,
                () -> studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(List.of("  "))
                )
        );
        assertThrows(
                InvalidStudentSkillsException.class,
                () -> studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(List.of("x".repeat(81)))
                )
        );
    }

    @Test
    void rejectsMoreThanFiftySkills() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.of(student()));
        List<String> skills = java.util.stream.IntStream.range(0, 51)
                .mapToObj(index -> "Skill " + index)
                .toList();

        assertThrows(
                InvalidStudentSkillsException.class,
                () -> studentSkillsService.replaceSkills(
                        studentPrincipal(42L),
                        new StudentSkillsRequest(skills)
                )
        );
        verify(skillCatalogService, never()).getOrCreate(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void studentCannotLookUpSkillsUsingAnotherUserId() {
        when(studentRepository.findOneByUser_Id(42L)).thenReturn(Optional.empty());

        assertThrows(
                StudentNotFoundException.class,
                () -> studentSkillsService.getSkills(studentPrincipal(42L))
        );

        verify(studentRepository).findOneByUser_Id(42L);
        verify(studentRepository, never()).findOneByUser_Id(43L);
    }

    @Test
    void adminCannotUseSelfSkillsEndpoint() {
        assertThrows(
                AccessDeniedException.class,
                () -> studentSkillsService.getSkills(new JwtPrincipal(99L, "admin@example.com", UserRole.ADMIN))
        );

        verify(studentRepository, never()).findOneByUser_Id(org.mockito.ArgumentMatchers.anyLong());
    }

    private JwtPrincipal studentPrincipal(Long userId) {
        return new JwtPrincipal(userId, "student@example.com", UserRole.STUDENT);
    }

    private Student student() {
        Student student = new Student();
        student.setId(5L);
        return student;
    }

    private Skill skill(String name, Long id) {
        Skill skill = new Skill(name);
        try {
            Field idField = Skill.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(skill, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Could not create Skill test fixture", exception);
        }
        return skill;
    }
}
