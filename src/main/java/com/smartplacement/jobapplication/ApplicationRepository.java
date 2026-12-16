package com.smartplacement.jobapplication;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    @Override
    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    List<Application> findAll();

    @Override
    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Page<Application> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Optional<Application> findById(Long id);

    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    List<Application> findByStudent_Id(Long studentId);

    @EntityGraph(attributePaths = {"job", "job.company"})
    Page<Application> findByStudent_Id(Long studentId, Pageable pageable);

    @Query(value = """
            SELECT CAST(a.applied_at AS DATE) AS applicationDate,
                   a.status AS status,
                   COUNT(*) AS applicationCount
            FROM applications a
            WHERE a.student_id = :studentId
              AND (:fromInclusive IS NULL OR a.applied_at >= :fromInclusive)
              AND (:toExclusive IS NULL OR a.applied_at < :toExclusive)
            GROUP BY CAST(a.applied_at AS DATE), a.status
            ORDER BY CAST(a.applied_at AS DATE), a.status
            """, nativeQuery = true)
    List<ApplicationAnalyticsRow> findAnalyticsRows(
            @Param("studentId") Long studentId,
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive);

    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    List<Application> findByJob_Company_Id(Long companyId);

    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Page<Application> findByJob_Company_Id(Long companyId, Pageable pageable);

    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Optional<Application> findByIdAndStudent_Id(Long id, Long studentId);

    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Optional<Application> findByIdAndJob_Company_Id(Long id, Long companyId);

    boolean existsByStudent_IdAndJob_Id(Long studentId, Long jobId);

    boolean existsByStudent_IdAndExternalUrlHash(Long studentId, String externalUrlHash);

    @Query("""
            select application from Application application
            where application.student.id = :studentId
              and (:status is null or application.status = :status)
              and (:source is null or application.source = :source)
            """)
    @EntityGraph(attributePaths = {"student", "job", "job.company"})
    Page<Application> findByStudent_IdAndFilters(
            @Param("studentId") Long studentId,
            @Param("status") ApplicationStatus status,
            @Param("source") ApplicationSource source,
            Pageable pageable);
}
