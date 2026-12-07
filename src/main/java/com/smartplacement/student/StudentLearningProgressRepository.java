package com.smartplacement.student;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentLearningProgressRepository extends JpaRepository<StudentLearningProgress, Long> {

    Optional<StudentLearningProgress> findByStudent_IdAndNormalizedSkillName(
            Long studentId,
            String normalizedSkillName);

    List<StudentLearningProgress> findAllByStudent_IdAndNormalizedSkillNameIn(
            Long studentId,
            List<String> normalizedSkillNames);
}
