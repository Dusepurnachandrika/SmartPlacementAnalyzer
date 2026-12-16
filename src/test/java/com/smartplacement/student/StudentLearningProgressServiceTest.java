package com.smartplacement.student;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class StudentLearningProgressServiceTest {

    @Mock
    private StudentSkillRecommendationService recommendationService;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private StudentLearningProgressRepository progressRepository;

    @Mock
    private StudentLearningProgressHistoryRepository progressHistoryRepository;

    @Mock
    private UserRepository userRepository;

    private StudentLearningProgressService progressService;
    private final JwtPrincipal studentPrincipal =
            new JwtPrincipal(42L, "student@example.com", UserRole.STUDENT);
    private final Student student = student(101L);

    @BeforeEach
    void setUp() {
        progressService = new StudentLearningProgressService(
                recommendationService,
                studentRepository,
                progressRepository,
                progressHistoryRepository,
                userRepository,
                new CareerRoleCatalog()
        );
    }

    @Test
    void savesProgressForAuthenticatedStudentAndMatchesSkillCaseInsensitively() {
        prepareRecommendations();
        prepareStudentLock();
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "python"))
                .thenReturn(Optional.empty());
        when(progressRepository.save(any(StudentLearningProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        prepareHistoryPersistence();

        LearningRoadmapProgressResponse response = progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("  pYtHoN ", LearningProgressStatus.IN_PROGRESS)
        );

        assertEquals("Python", response.skillName());
        assertEquals(LearningProgressStatus.IN_PROGRESS, response.progressStatus());
        verify(studentRepository).findByIdForUpdate(101L);
        verify(progressRepository).findByStudent_IdAndNormalizedSkillName(101L, "python");
        verify(progressRepository).save(any(StudentLearningProgress.class));
        assertHistory(null, LearningProgressStatus.IN_PROGRESS);
    }

    @Test
    void updatesSkillToCompleted() {
        prepareRecommendations();
        prepareStudentLock();
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "python"))
                .thenReturn(Optional.empty());
        when(progressRepository.save(any(StudentLearningProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        prepareHistoryPersistence();

        LearningRoadmapProgressResponse response = progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("Python", LearningProgressStatus.COMPLETED)
        );

        assertEquals(LearningProgressStatus.COMPLETED, response.progressStatus());
        assertHistory(null, LearningProgressStatus.COMPLETED);
    }

    @Test
    void recordsSavedNotStartedStatusAsTheFromStatus() {
        prepareRecommendations();
        prepareStudentLock();
        StudentLearningProgress existing = progress(
                student,
                "Python",
                "python",
                LearningProgressStatus.NOT_STARTED
        );
        existing.setId(99L);
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "python"))
                .thenReturn(Optional.of(existing));
        when(progressRepository.save(any(StudentLearningProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        prepareHistoryPersistence();

        progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("pYtHoN", LearningProgressStatus.IN_PROGRESS)
        );

        assertHistory(LearningProgressStatus.NOT_STARTED, LearningProgressStatus.IN_PROGRESS);
    }

    @Test
    void repeatedUpdatesReuseTheExistingProgressRecord() {
        prepareRecommendations();
        prepareStudentLock();
        AtomicReference<StudentLearningProgress> existing = new AtomicReference<>();
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "python"))
                .thenAnswer(invocation -> Optional.ofNullable(existing.get()));
        when(progressRepository.save(any(StudentLearningProgress.class))).thenAnswer(invocation -> {
            StudentLearningProgress saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(99L);
            }
            existing.set(saved);
            return saved;
        });
        prepareHistoryPersistence();

        progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("Python", LearningProgressStatus.IN_PROGRESS)
        );
        LearningRoadmapProgressResponse response = progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("python", LearningProgressStatus.COMPLETED)
        );

        assertEquals(99L, existing.get().getId());
        assertEquals(LearningProgressStatus.COMPLETED, response.progressStatus());
        verify(progressRepository, times(2)).save(any(StudentLearningProgress.class));
        verify(studentRepository, times(2)).findByIdForUpdate(101L);

        ArgumentCaptor<StudentLearningProgressHistory> captor =
                ArgumentCaptor.forClass(StudentLearningProgressHistory.class);
        verify(progressHistoryRepository, times(2)).save(captor.capture());
        assertHistoryEvent(captor.getAllValues().getFirst(), null, LearningProgressStatus.IN_PROGRESS);
        assertHistoryEvent(
                captor.getAllValues().getLast(),
                LearningProgressStatus.IN_PROGRESS,
                LearningProgressStatus.COMPLETED
        );
    }

    @Test
    void rejectsSkillsThatAreNotPartOfTheSelectedCareerRoadmap() {
        prepareRecommendations();

        assertThrows(
                InvalidLearningProgressException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("Rust", LearningProgressStatus.IN_PROGRESS)
                )
        );

        verify(studentRepository, never()).findByIdForUpdate(anyLong());
        verify(progressRepository, never()).save(any(StudentLearningProgress.class));
        verify(progressHistoryRepository, never()).save(any(StudentLearningProgressHistory.class));
    }

    @Test
    void reusesExistingProgressStoredUnderARoleSkillAlias() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(new StudentLearningProfileSnapshot(
                        101L,
                        "Asha",
                        "Java Backend Developer",
                        List.of()
                ));
        prepareStudentLock();
        StudentLearningProgress existing = progress(
                student,
                "Java",
                "java",
                LearningProgressStatus.IN_PROGRESS
        );
        existing.setId(99L);
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "core java"))
                .thenReturn(Optional.empty());
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "java"))
                .thenReturn(Optional.of(existing));
        when(progressRepository.save(existing)).thenReturn(existing);
        prepareHistoryPersistence();

        LearningRoadmapProgressResponse response = progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("Core Java", LearningProgressStatus.COMPLETED)
        );

        assertEquals("Core Java", response.skillName());
        assertEquals(99L, existing.getId());
        ArgumentCaptor<StudentLearningProgressHistory> captor =
                ArgumentCaptor.forClass(StudentLearningProgressHistory.class);
        verify(progressHistoryRepository).save(captor.capture());
        assertEquals("Core Java", captor.getValue().getSkillName());
        assertEquals("core java", captor.getValue().getNormalizedSkillName());
        assertEquals(LearningProgressStatus.IN_PROGRESS, captor.getValue().getFromStatus());
        assertEquals(LearningProgressStatus.COMPLETED, captor.getValue().getToStatus());
        verify(progressRepository, times(1)).save(existing);
    }

    @Test
    void rejectsProgressChangesForSkillsAlreadyInTheStudentSkillList() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(new StudentLearningProfileSnapshot(
                        101L,
                        "Asha",
                        "Java Backend Developer",
                        List.of("Java")
                ));

        assertThrows(
                InvalidLearningProgressException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("Core Java", LearningProgressStatus.IN_PROGRESS)
                )
        );

        verify(studentRepository, never()).findByIdForUpdate(anyLong());
        verify(progressRepository, never()).save(any(StudentLearningProgress.class));
    }

    @Test
    void doesNotRecordHistoryWhenProgressPersistenceFails() {
        prepareRecommendations();
        prepareStudentLock();
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(101L, "python"))
                .thenReturn(Optional.empty());
        when(progressRepository.save(any(StudentLearningProgress.class)))
                .thenThrow(new DataIntegrityViolationException("progress insert failed"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.IN_PROGRESS)
                )
        );

        verify(progressHistoryRepository, never()).save(any(StudentLearningProgressHistory.class));
    }

    @Test
    void rejectsBlankSkillNamesAndMissingStatusesBeforePersistence() {
        assertThrows(
                InvalidLearningProgressException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("  ", LearningProgressStatus.IN_PROGRESS)
                )
        );
        assertThrows(
                InvalidLearningProgressException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("Python", null)
                )
        );

        verify(recommendationService, never()).getLearningProfileSnapshot(any());
        verify(progressHistoryRepository, never()).save(any(StudentLearningProgressHistory.class));
    }

    @Test
    void propagatesMissingStudentProfileFromAuthenticatedLookup() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenThrow(new StudentNotFoundException());

        assertThrows(
                StudentNotFoundException.class,
                () -> progressService.updateProgress(
                        studentPrincipal,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.COMPLETED)
                )
        );
        verify(studentRepository, never()).findByIdForUpdate(anyLong());
        verify(progressHistoryRepository, never()).save(any(StudentLearningProgressHistory.class));
    }

    @Test
    void serializesProgressUsingOnlyTheAuthenticatedStudentsProfileId() {
        prepareRecommendations();
        prepareStudentLock();
        when(progressRepository.findByStudent_IdAndNormalizedSkillName(eq(101L), eq("python")))
                .thenReturn(Optional.empty());
        when(progressRepository.save(any(StudentLearningProgress.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        prepareHistoryPersistence();

        progressService.updateProgress(
                studentPrincipal,
                new LearningRoadmapProgressRequest("Python", LearningProgressStatus.IN_PROGRESS)
        );

        verify(progressRepository).findByStudent_IdAndNormalizedSkillName(101L, "python");
        verify(progressRepository, never()).findByStudent_IdAndNormalizedSkillName(eq(202L), any());
        verify(studentRepository).findByIdForUpdate(101L);
        verify(studentRepository, never()).findByIdForUpdate(202L);
        verify(progressHistoryRepository).save(any(StudentLearningProgressHistory.class));
    }

    @Test
    void rejectsNonStudentPrincipalThroughRecommendationOwnershipCheck() {
        JwtPrincipal admin = new JwtPrincipal(1L, "admin@example.com", UserRole.ADMIN);
        JwtPrincipal company = new JwtPrincipal(2L, "company@example.com", UserRole.COMPANY);
        when(recommendationService.getLearningProfileSnapshot(admin))
                .thenThrow(new AccessDeniedException("Access denied"));
        when(recommendationService.getLearningProfileSnapshot(company))
                .thenThrow(new AccessDeniedException("Access denied"));

        assertThrows(
                AccessDeniedException.class,
                () -> progressService.updateProgress(
                        admin,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.COMPLETED)
                )
        );
        assertThrows(
                AccessDeniedException.class,
                () -> progressService.updateProgress(
                        company,
                        new LearningRoadmapProgressRequest("Python", LearningProgressStatus.COMPLETED)
                )
        );
        verify(studentRepository, never()).findByIdForUpdate(anyLong());
        verify(progressHistoryRepository, never()).save(any(StudentLearningProgressHistory.class));
    }

    private void prepareRecommendations() {
        when(recommendationService.getLearningProfileSnapshot(studentPrincipal))
                .thenReturn(new StudentLearningProfileSnapshot(
                        101L,
                        "Asha",
                        "Software Engineer",
                        List.of()
                ));
    }

    private void prepareStudentLock() {
        when(studentRepository.findByIdForUpdate(101L)).thenReturn(Optional.of(student));
    }

    private void prepareHistoryPersistence() {
        User actor = mock(User.class);
        lenient().when(actor.getId()).thenReturn(studentPrincipal.userId());
        when(userRepository.getReferenceById(studentPrincipal.userId())).thenReturn(actor);
    }

    private void assertHistory(LearningProgressStatus fromStatus, LearningProgressStatus toStatus) {
        ArgumentCaptor<StudentLearningProgressHistory> captor =
                ArgumentCaptor.forClass(StudentLearningProgressHistory.class);
        verify(progressHistoryRepository).save(captor.capture());
        assertHistoryEvent(captor.getValue(), fromStatus, toStatus);
    }

    private void assertHistoryEvent(
            StudentLearningProgressHistory history,
            LearningProgressStatus fromStatus,
            LearningProgressStatus toStatus) {
        assertEquals(101L, history.getStudent().getId());
        assertEquals("Python", history.getSkillName());
        assertEquals("python", history.getNormalizedSkillName());
        assertEquals(fromStatus, history.getFromStatus());
        assertEquals(toStatus, history.getToStatus());
        assertEquals(42L, history.getActor().getId());
    }

    private static Student student(Long id) {
        Student student = new Student();
        student.setId(id);
        student.setFullName("Asha");
        student.setEmail("asha@example.com");
        return student;
    }

    private static StudentLearningProgress progress(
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
}
