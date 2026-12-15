package com.smartplacement.coding;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodingSubmissionRepository extends JpaRepository<CodingSubmission, Long> {
    Page<CodingSubmission> findByStudent_IdOrderBySubmittedAtDescIdDesc(
            Long studentId, Pageable pageable);
    Page<CodingSubmission> findByStudent_IdAndProblem_IdOrderBySubmittedAtDescIdDesc(
            Long studentId, Long problemId, Pageable pageable);
}
