package com.smartplacement.student;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

public interface StudentLearningProgressHistoryRepository
        extends Repository<StudentLearningProgressHistory, Long> {

    StudentLearningProgressHistory save(StudentLearningProgressHistory history);

    Page<StudentLearningProgressHistory> findAllByStudent_Id(Long studentId, Pageable pageable);

    List<StudentLearningProgressHistory> findAllByStudent_IdOrderByChangedAtAscIdAsc(Long studentId);

    List<StudentLearningProgressHistory> findAllByStudent_IdAndNormalizedSkillNameOrderByChangedAtAscIdAsc(
            Long studentId,
            String normalizedSkillName);
}
