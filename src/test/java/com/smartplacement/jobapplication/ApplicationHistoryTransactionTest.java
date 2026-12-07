package com.smartplacement.jobapplication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobStatus;
import com.smartplacement.job.JobType;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:application-history-transaction-test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
@Import(ApplicationService.class)
class ApplicationHistoryTransactionTest {

    @Autowired
    private ApplicationService applicationService;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private ApplicationStatusHistoryRepository applicationStatusHistoryRepository;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void applicationCreationRollsBackWhenHistoryPersistenceFails() {
        User user = persistUser();
        Student student = persistStudent(user);
        Job job = persistJob(persistCompany());
        when(applicationStatusHistoryRepository.save(any(ApplicationStatusHistory.class)))
                .thenThrow(new DataIntegrityViolationException("history insert failed"));

        assertThrows(
                DataIntegrityViolationException.class,
                () -> applicationService.apply(
                        new JwtPrincipal(user.getId(), user.getEmail(), UserRole.STUDENT),
                        new ApplicationRequest(job.getId())
                )
        );

        assertEquals(0, applicationRepository.count());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void applicationStatusChangeRollsBackWhenHistoryPersistenceFails() {
        User studentUser = persistUser();
        Student student = persistStudent(studentUser);
        Job job = persistJob(persistCompany());
        Application application = new Application();
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);
        application = applicationRepository.saveAndFlush(application);
        User admin = persistUser(UserRole.ADMIN);

        when(applicationStatusHistoryRepository.save(any(ApplicationStatusHistory.class)))
                .thenThrow(new DataIntegrityViolationException("history insert failed"));

        Long applicationId = application.getId();
        assertThrows(
                DataIntegrityViolationException.class,
                () -> applicationService.updateStatus(
                        applicationId,
                        new ApplicationStatusRequest(ApplicationStatus.SHORTLISTED),
                        new JwtPrincipal(admin.getId(), admin.getEmail(), UserRole.ADMIN)
                )
        );

        assertEquals(
                ApplicationStatus.PENDING,
                applicationRepository.findById(applicationId).orElseThrow().getStatus()
        );
    }

    private User persistUser() {
        return persistUser(UserRole.STUDENT);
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
        user.setFullName("Transaction Student");
        user.setEmail("transaction-" + System.nanoTime() + "@example.com");
        user.setPassword("not-a-real-password-hash");
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Student persistStudent(User user) {
        Student student = new Student();
        student.setFullName(user.getFullName());
        student.setEmail(user.getEmail());
        student.setUser(user);
        return studentRepository.saveAndFlush(student);
    }

    private Company persistCompany() {
        Company company = new Company();
        company.setCompanyName("Acme");
        company.setIndustry("Technology");
        return companyRepository.saveAndFlush(company);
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
}
