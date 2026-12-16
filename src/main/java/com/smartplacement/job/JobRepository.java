package com.smartplacement.job;

import com.smartplacement.company.CompanyCategory;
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

    @Query("""
            select job from Job job
            where (:status is null or job.status = :status)
              and (:companyId is null or job.company.id = :companyId)
              and (:keyword is null or :keyword = ''
                   or lower(job.title) like lower(concat('%', :keyword, '%'))
                   or lower(job.location) like lower(concat('%', :keyword, '%')))
              and (:opportunityType is null or job.opportunityType = :opportunityType)
              and (:companyCategory is null or job.company.companyCategory = :companyCategory)
              and (:workMode is null or job.workMode = :workMode)
              and (:experienceRequirement is null or job.experienceRequirement = :experienceRequirement)
              and (:targetRole is null or lower(job.title) like lower(concat('%', :targetRole, '%')))
              and (:skills is null or lower(coalesce(job.requiredSkills, '')) like lower(concat('%', :skills, '%')))
              and (:location is null or lower(job.location) like lower(concat('%', :location, '%')))
            """)
    @EntityGraph(attributePaths = {"company"})
    List<Job> searchOpportunities(
            @Param("status") JobStatus status,
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("opportunityType") OpportunityType opportunityType,
            @Param("companyCategory") CompanyCategory companyCategory,
            @Param("workMode") WorkMode workMode,
            @Param("experienceRequirement") ExperienceRequirement experienceRequirement,
            @Param("targetRole") String targetRole,
            @Param("skills") String skills,
            @Param("location") String location
    );

    @Query("""
            select job from Job job
            where (:status is null or job.status = :status)
              and (:companyId is null or job.company.id = :companyId)
              and (:keyword is null or :keyword = ''
                   or lower(job.title) like lower(concat('%', :keyword, '%'))
                   or lower(job.location) like lower(concat('%', :keyword, '%')))
              and (:opportunityType is null or job.opportunityType = :opportunityType)
              and (:companyCategory is null or job.company.companyCategory = :companyCategory)
              and (:workMode is null or job.workMode = :workMode)
              and (:experienceRequirement is null or job.experienceRequirement = :experienceRequirement)
              and (:targetRole is null or lower(job.title) like lower(concat('%', :targetRole, '%')))
              and (:skills is null or lower(coalesce(job.requiredSkills, '')) like lower(concat('%', :skills, '%')))
              and (:location is null or lower(job.location) like lower(concat('%', :location, '%')))
            """)
    @EntityGraph(attributePaths = {"company"})
    Page<Job> searchOpportunities(
            @Param("status") JobStatus status,
            @Param("companyId") Long companyId,
            @Param("keyword") String keyword,
            @Param("opportunityType") OpportunityType opportunityType,
            @Param("companyCategory") CompanyCategory companyCategory,
            @Param("workMode") WorkMode workMode,
            @Param("experienceRequirement") ExperienceRequirement experienceRequirement,
            @Param("targetRole") String targetRole,
            @Param("skills") String skills,
            @Param("location") String location,
            Pageable pageable
    );
}
