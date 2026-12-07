package com.smartplacement.jobapplication;

import com.smartplacement.company.Company;
import com.smartplacement.company.CompanyRepository;
import com.smartplacement.common.response.InvalidPageRequestException;
import com.smartplacement.job.Job;
import com.smartplacement.job.JobNotFoundException;
import com.smartplacement.job.JobRepository;
import com.smartplacement.job.JobStatus;
import com.smartplacement.security.JwtPrincipal;
import com.smartplacement.student.Student;
import com.smartplacement.student.StudentRepository;
import com.smartplacement.user.User;
import com.smartplacement.user.UserRepository;
import com.smartplacement.user.UserRole;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationService {

    private static final String DUPLICATE_APPLICATION_CONSTRAINT = "uk_applications_student_job";

    private final ApplicationRepository applicationRepository;
    private final ApplicationStatusHistoryRepository applicationStatusHistoryRepository;
    private final StudentRepository studentRepository;
    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            ApplicationStatusHistoryRepository applicationStatusHistoryRepository,
            StudentRepository studentRepository,
            JobRepository jobRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository) {
        this.applicationRepository = applicationRepository;
        this.applicationStatusHistoryRepository = applicationStatusHistoryRepository;
        this.studentRepository = studentRepository;
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ApplicationResponse apply(JwtPrincipal principal, ApplicationRequest request) {
        requireRole(principal, UserRole.STUDENT);
        Student student = requireStudent(principal.userId());
        Job job = jobRepository.findById(request.jobId())
                .orElseThrow(() -> new JobNotFoundException(request.jobId()));

        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApplicationConflictException("Applications are closed for this job");
        }
        if (applicationRepository.existsByStudent_IdAndJob_Id(student.getId(), job.getId())) {
            throw duplicateApplication();
        }

        Application application = new Application();
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);

        Application savedApplication;
        try {
            savedApplication = applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateApplicationConstraint(exception)) {
                throw duplicateApplication();
            }
            throw exception;
        }
        recordStatusHistory(savedApplication, null, ApplicationStatus.PENDING, principal);
        return toResponse(savedApplication);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getAll(JwtPrincipal principal) {
        return switch (principal.role()) {
            case STUDENT -> studentRepository.findByUser_Id(requireUserId(principal))
                    .stream()
                    .findFirst()
                    .map(student -> applicationRepository.findByStudent_Id(student.getId()))
                    .orElseGet(List::of)
                    .stream()
                    .map(this::toResponse)
                    .toList();
            case COMPANY -> applicationRepository.findByJob_Company_Id(requireCompany(principal).getId())
                    .stream()
                    .map(this::toResponse)
                    .toList();
            case ADMIN -> applicationRepository.findAll()
                    .stream()
                    .map(this::toResponse)
                    .toList();
        };
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getPage(JwtPrincipal principal, int pageNumber, int pageSize) {
        if (pageNumber < 0 || pageSize < 1 || pageSize > 100) {
            throw new InvalidPageRequestException();
        }
        Pageable pageable = PageRequest.of(pageNumber, pageSize);
        Page<Application> applications = switch (principal.role()) {
            case STUDENT -> studentRepository.findOneByUser_Id(requireUserId(principal))
                    .map(student -> applicationRepository.findByStudent_Id(student.getId(), pageable))
                    .orElseGet(() -> Page.empty(pageable));
            case COMPANY -> applicationRepository.findByJob_Company_Id(
                    requireCompany(principal).getId(),
                    pageable
            );
            case ADMIN -> applicationRepository.findAll(pageable);
        };
        return applications.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getById(Long id, JwtPrincipal principal) {
        return toResponse(findAccessibleApplication(id, principal));
    }

    @Transactional
    public ApplicationResponse updateStatus(
            Long id,
            ApplicationStatusRequest request,
            JwtPrincipal principal) {
        if (principal.role() == UserRole.STUDENT) {
            throw new AccessDeniedException("Access denied");
        }
        if (principal.role() != UserRole.COMPANY && principal.role() != UserRole.ADMIN) {
            throw new AccessDeniedException("Access denied");
        }
        if (request.status() != ApplicationStatus.SHORTLISTED
                && request.status() != ApplicationStatus.REJECTED) {
            throw new ApplicationConflictException("Only SHORTLISTED or REJECTED review statuses are allowed");
        }

        Application application = findAccessibleApplication(id, principal);
        requirePending(application);
        ApplicationStatus previousStatus = application.getStatus();
        application.setStatus(request.status());
        Application savedApplication = applicationRepository.saveAndFlush(application);
        recordStatusHistory(savedApplication, previousStatus, request.status(), principal);
        return toResponse(savedApplication);
    }

    @Transactional
    public ApplicationResponse withdraw(Long id, JwtPrincipal principal) {
        requireRole(principal, UserRole.STUDENT);
        Student student = requireStudent(principal.userId());
        Application application = applicationRepository.findByIdAndStudent_Id(id, student.getId())
                .orElseThrow(() -> new ApplicationNotFoundException(id));
        requirePending(application);
        ApplicationStatus previousStatus = application.getStatus();
        application.setStatus(ApplicationStatus.WITHDRAWN);
        Application savedApplication = applicationRepository.saveAndFlush(application);
        recordStatusHistory(savedApplication, previousStatus, ApplicationStatus.WITHDRAWN, principal);
        return toResponse(savedApplication);
    }

    private void recordStatusHistory(
            Application application,
            ApplicationStatus fromStatus,
            ApplicationStatus toStatus,
            JwtPrincipal principal) {
        User actor = userRepository.getReferenceById(requireUserId(principal));
        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setApplication(application);
        history.setFromStatus(fromStatus);
        history.setToStatus(toStatus);
        history.setActor(actor);
        applicationStatusHistoryRepository.save(history);
    }

    private Application findAccessibleApplication(Long id, JwtPrincipal principal) {
        return switch (principal.role()) {
            case ADMIN -> applicationRepository.findById(id)
                    .orElseThrow(() -> new ApplicationNotFoundException(id));
            case STUDENT -> {
                Student student = requireStudent(principal.userId());
                yield applicationRepository.findByIdAndStudent_Id(id, student.getId())
                        .orElseThrow(() -> new ApplicationNotFoundException(id));
            }
            case COMPANY -> {
                Company company = requireCompany(principal);
                yield applicationRepository.findByIdAndJob_Company_Id(id, company.getId())
                        .orElseThrow(() -> new ApplicationNotFoundException(id));
            }
        };
    }

    private Student requireStudent(Long userId) {
        return studentRepository.findByUser_Id(requireUserId(userId))
                .stream()
                .findFirst()
                .orElseThrow(ApplicationProfileNotFoundException::new);
    }

    private Company requireCompany(JwtPrincipal principal) {
        return companyRepository.findByUser_Id(requireUserId(principal))
                .orElseThrow(() -> new AccessDeniedException("No Company is assigned to this user"));
    }

    private Long requireUserId(JwtPrincipal principal) {
        return requireUserId(principal.userId());
    }

    private Long requireUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new AccessDeniedException("Access denied");
        }
        return userId;
    }

    private void requireRole(JwtPrincipal principal, UserRole expectedRole) {
        if (principal.role() != expectedRole) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private void requirePending(Application application) {
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new ApplicationConflictException("Only PENDING applications can change status");
        }
    }

    private ApplicationConflictException duplicateApplication() {
        return new ApplicationConflictException("Student has already applied to this job");
    }

    private boolean isDuplicateApplicationConstraint(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && DUPLICATE_APPLICATION_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName())) {
                return true;
            }
        }
        return false;
    }

    private ApplicationResponse toResponse(Application application) {
        return new ApplicationResponse(
                application.getId(),
                application.getStudent().getId(),
                application.getStudent().getFullName(),
                application.getJob().getId(),
                application.getJob().getTitle(),
                application.getJob().getCompany().getId(),
                application.getJob().getCompany().getCompanyName(),
                application.getStatus(),
                application.getAppliedAt(),
                application.getUpdatedAt()
        );
    }
}
