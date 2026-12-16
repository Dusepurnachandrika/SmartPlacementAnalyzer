package com.smartplacement.jobapplication;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.jobapplication.ApplicationSource;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRole;
import jakarta.persistence.Column;
import jakarta.persistence.EntityManager;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:application-repository-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
class ApplicationRepositoryTest {

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationStatusHistoryRepository applicationStatusHistoryRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void externalUrlHashMappingUsesTheV13FixedWidthColumnDefinition() throws NoSuchFieldException {
        Column column = Application.class.getDeclaredField("externalUrlHash").getAnnotation(Column.class);

        assertEquals("CHAR(64)", column.columnDefinition());
        assertEquals(64, column.length());
    }

    @Test
    void databaseConstraintRejectsDuplicateStudentJobApplications() {
        Student student = persistStudent();
        Job job = persistJob(persistCompany());

        applicationRepository.saveAndFlush(application(student, job));
        assertThrows(
                DataIntegrityViolationException.class,
                () -> applicationRepository.saveAndFlush(application(student, job)));
    }

    @Test
    void storesExternalApplicationWithoutJobAndPreventsDuplicateListingForStudent() {
        Student student = persistStudent();
        Application external = new Application();
        external.setStudent(student);
        external.setSource(ApplicationSource.LINKEDIN);
        external.setExternalCompanyName("Example Labs");
        external.setExternalJobTitle("Platform Intern");
        external.setApplicationUrl("https://linkedin.example/jobs/123");
        external.setExternalUrlHash("canonical-listing-hash");
        external.setStatus(ApplicationStatus.APPLIED);
        external.setNotes("Follow up");
        external.setFollowUpDate(LocalDate.now().plusDays(7));

        Application saved = applicationRepository.saveAndFlush(external);
        entityManager.clear();

        Application loaded = applicationRepository.findByStudent_Id(student.getId()).getFirst();
        assertEquals(saved.getId(), loaded.getId());
        assertNull(loaded.getJob());
        assertEquals(ApplicationSource.LINKEDIN, loaded.getSource());
        assertEquals("Example Labs", loaded.getExternalCompanyName());
        assertEquals("https://linkedin.example/jobs/123", loaded.getApplicationUrl());
        assertEquals(ApplicationStatus.APPLIED, loaded.getStatus());
        assertTrue(applicationRepository.existsByStudent_IdAndExternalUrlHash(
                student.getId(), "canonical-listing-hash"));

        Application duplicate = new Application();
        duplicate.setStudent(student);
        duplicate.setSource(ApplicationSource.LINKEDIN);
        duplicate.setExternalUrlHash("canonical-listing-hash");
        duplicate.setStatus(ApplicationStatus.APPLIED);
        assertThrows(DataIntegrityViolationException.class,
                () -> applicationRepository.saveAndFlush(duplicate));
    }

    @Test
    void applicationQueriesCanScopeByStudentAndCompany() {
        Student student = persistStudent();
        Company company = persistCompany();
        Job job = persistJob(company);
        applicationRepository.saveAndFlush(application(student, job));

        assertEquals(1, applicationRepository.findByStudent_Id(student.getId()).size());
        assertEquals(1, applicationRepository.findByJob_Company_Id(company.getId()).size());
        assertEquals(company.getCompanyName(), applicationRepository.findAll().getFirst()
                .getJob().getCompany().getCompanyName());
    }

    @Test
    void analyticsDateBoundsAreInclusiveAndRowsAreScopedToTheStudent() {
        Student student = persistStudent();
        Student otherStudent = persistStudent();
        Company company = persistCompany();
        LocalDateTime from = LocalDateTime.of(2026, 3, 1, 0, 0);
        LocalDateTime toExclusive = LocalDateTime.of(2026, 4, 1, 0, 0);

        Application atStart = application(student, persistJob(company));
        atStart.setAppliedAt(from);
        atStart.setStatus(ApplicationStatus.PENDING);
        applicationRepository.saveAndFlush(atStart);
        Application sameDay = application(student, persistJob(company));
        sameDay.setAppliedAt(from.plusHours(12));
        sameDay.setStatus(ApplicationStatus.PENDING);
        applicationRepository.saveAndFlush(sameDay);

        Application atEnd = application(student, persistJob(company));
        atEnd.setAppliedAt(toExclusive.minusNanos(1_000));
        atEnd.setStatus(ApplicationStatus.SHORTLISTED);
        applicationRepository.saveAndFlush(atEnd);

        Application beforeRange = application(student, persistJob(company));
        beforeRange.setAppliedAt(from.minusNanos(1_000));
        applicationRepository.saveAndFlush(beforeRange);

        Application otherStudentApplication = application(otherStudent, persistJob(company));
        otherStudentApplication.setAppliedAt(from);
        applicationRepository.saveAndFlush(otherStudentApplication);

        List<ApplicationAnalyticsRow> rows = applicationRepository.findAnalyticsRows(
                student.getId(),
                from,
                toExclusive
        );

        assertEquals(2, rows.size());
        assertEquals(List.of(ApplicationStatus.PENDING, ApplicationStatus.SHORTLISTED),
                rows.stream().map(ApplicationAnalyticsRow::getStatus).toList());
        assertEquals(List.of(from.toLocalDate(), toExclusive.toLocalDate().minusDays(1)),
                rows.stream().map(ApplicationAnalyticsRow::getApplicationDate).toList());
        assertEquals(List.of(2L, 1L), rows.stream().map(ApplicationAnalyticsRow::getApplicationCount).toList());
    }

    @Test
    void applicationHistoryPageIsStudentScopedAndSortedByApplicationTime() {
        Student student = persistStudent();
        Student otherStudent = persistStudent();
        Company company = persistCompany();
        Application first = application(student, persistJob(company));
        first.setAppliedAt(LocalDateTime.of(2026, 3, 1, 10, 0));
        applicationRepository.saveAndFlush(first);
        Application second = application(student, persistJob(company));
        second.setAppliedAt(LocalDateTime.of(2026, 3, 2, 10, 0));
        applicationRepository.saveAndFlush(second);
        applicationRepository.saveAndFlush(application(otherStudent, persistJob(company)));

        Page<Application> page = applicationRepository.findByStudent_Id(
                student.getId(),
                PageRequest.of(0, 1, Sort.by(Sort.Order.desc("appliedAt"), Sort.Order.desc("id")))
        );

        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getContent().size());
        assertEquals(second.getId(), page.getContent().getFirst().getId());
        assertEquals(true, page.hasNext());
    }

    @Test
    void applicationTimestampsAreCreatedAndUpdatedByTheEntity() {
        Student student = persistStudent();
        Job job = persistJob(persistCompany());
        Application application = applicationRepository.saveAndFlush(application(student, job));
        assertNotNull(application.getAppliedAt());
        assertNotNull(application.getUpdatedAt());

        application.setStatus(ApplicationStatus.SHORTLISTED);
        Application updated = applicationRepository.saveAndFlush(application);

        assertFalse(updated.getUpdatedAt().isBefore(updated.getAppliedAt()));
    }

    @Test
    void applicationStatusHistoryPersistsInitialAndTransitionStatuses() {
        Student student = persistStudent();
        Job job = persistJob(persistCompany());
        Application application = applicationRepository.saveAndFlush(application(student, job));

        ApplicationStatusHistory initialEvent = new ApplicationStatusHistory();
        initialEvent.setApplication(application);
        initialEvent.setToStatus(ApplicationStatus.PENDING);
        applicationStatusHistoryRepository.save(initialEvent);

        ApplicationStatusHistory transitionEvent = new ApplicationStatusHistory();
        transitionEvent.setApplication(application);
        transitionEvent.setFromStatus(ApplicationStatus.PENDING);
        transitionEvent.setToStatus(ApplicationStatus.SHORTLISTED);
        applicationStatusHistoryRepository.save(transitionEvent);
        entityManager.flush();
        entityManager.clear();

        var history = applicationStatusHistoryRepository
                .findAllByApplication_IdOrderByChangedAtAscIdAsc(application.getId());

        assertEquals(2, history.size());
        assertNull(history.getFirst().getFromStatus());
        assertEquals(ApplicationStatus.PENDING, history.getFirst().getToStatus());
        assertEquals(ApplicationStatus.PENDING, history.getLast().getFromStatus());
        assertEquals(ApplicationStatus.SHORTLISTED, history.getLast().getToStatus());
        assertNotNull(history.getFirst().getChangedAt());
        assertEquals(2, applicationStatusHistoryRepository
                .findAllByApplication_IdInOrderByChangedAtAscIdAsc(List.of(application.getId()))
                .size());

        history.getFirst().setToStatus(ApplicationStatus.REJECTED);
        entityManager.flush();
        entityManager.clear();

        assertEquals(
                ApplicationStatus.PENDING,
                applicationStatusHistoryRepository
                        .findAllByApplication_IdOrderByChangedAtAscIdAsc(application.getId())
                        .getFirst()
                        .getToStatus()
        );
    }

    @Test
    void companyOwnerIsUniqueAndLegacyCompaniesCanRemainUnassigned() {
        User companyUser = persistUser(UserRole.COMPANY);
        Company unassignedCompany = persistCompany();
        assertNull(unassignedCompany.getUser());

        Company ownedCompany = persistCompany();
        ownedCompany.setUser(companyUser);
        companyRepository.saveAndFlush(ownedCompany);
        assertEquals(ownedCompany.getId(), companyRepository.findByUser_Id(companyUser.getId())
                .orElseThrow().getId());

        Company secondOwnedCompany = persistCompany();
        secondOwnedCompany.setUser(companyUser);
        assertThrows(
                DataIntegrityViolationException.class,
                () -> companyRepository.saveAndFlush(secondOwnedCompany));
    }

    private Company persistCompany() {
        Company company = new Company();
        company.setCompanyName("Acme");
        company.setIndustry("Technology");
        entityManager.persist(company);
        entityManager.flush();
        return company;
    }

    private Student persistStudent() {
        User user = persistUser(UserRole.STUDENT);
        Student student = new Student();
        student.setFullName("Test Student");
        student.setEmail(user.getEmail());
        student.setUser(user);
        return studentRepository.saveAndFlush(student);
    }

    private Job persistJob(Company company) {
        Job job = new Job();
        job.setCompany(company);
        job.setTitle("Java Engineer");
        job.setDescription("Role description");
        job.setLocation("Remote");
        job.setJobType(JobType.FULL_TIME);
        job.setApplicationDeadline(LocalDate.now().plusDays(7));
        job.setStatus(JobStatus.OPEN);
        return jobRepository.saveAndFlush(job);
    }

    private User persistUser(UserRole role) {
        User user;
        try {
            Constructor<User> constructor = User.class.getDeclaredConstructor();
            constructor.setAccessible(true);
            user = constructor.newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException
                 | InvocationTargetException exception) {
            throw new AssertionError("Could not create test User entity", exception);
        }
        user.setFullName("Test User");
        user.setEmail(role.name().toLowerCase() + "-" + System.nanoTime() + "@example.com");
        user.setPassword("not-a-real-password-hash");
        user.setRole(role);
        entityManager.persist(user);
        entityManager.flush();
        return user;
    }

    private Application application(Student student, Job job) {
        Application application = new Application();
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);
        return application;
    }
}
