package com.smartplacement.job;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByStatus(JobStatus status);

    @EntityGraph(attributePaths = {"company"})
    List<Job> findAllByStatusOrderByIdAsc(JobStatus status);

    long countByJobType(JobType jobType);

    List<Job> findByCompany_Id(Long companyId);

    Optional<Job> findByIdAndCompany_Id(Long id, Long companyId);

    List<Job> findByTitleContainingIgnoreCaseOrLocationContainingIgnoreCase(String title, String location);

    default List<Job> findOpenJobs() {
        return findByStatus(JobStatus.OPEN);
    }

    @Query("""
            select job from Job job
            where (:status is null or job.status = :status)
              and (:companyId is null or job.company.id = :companyId)
              and (:keyword is null or :keyword = ''
                   or lower(job.title) like lower(concat('%', :keyword, '%'))
                   or lower(job.location) like lower(concat('%', :keyword, '%')))
            """)
    @EntityGraph(attributePaths = {"company"})
    List<Job> searchJobs(
            @Param("status") JobStatus status,
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword
    );

    @Query("""
            select job from Job job
            where (:status is null or job.status = :status)
              and (:companyId is null or job.company.id = :companyId)
              and (:keyword is null or :keyword = ''
                   or lower(job.title) like lower(concat('%', :keyword, '%'))
                   or lower(job.location) like lower(concat('%', :keyword, '%')))
            """)
    @EntityGraph(attributePaths = {"company"})
    Page<Job> searchJobs(
            @Param("status") JobStatus status,
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            Pageable pageable
    );
}
