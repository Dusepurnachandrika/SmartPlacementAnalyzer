package com.smartplacement.coding;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodingProblemTestCaseRepository
        extends JpaRepository<CodingProblemTestCase, Long> {
    List<CodingProblemTestCase> findByProblem_IdOrderByTestOrderAsc(Long problemId);
}
