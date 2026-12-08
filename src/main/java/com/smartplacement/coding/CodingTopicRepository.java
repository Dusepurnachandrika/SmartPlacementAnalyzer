package com.smartplacement.coding;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CodingTopicRepository extends JpaRepository<CodingTopic, Long> {

    @Query("""
            select new com.smartplacement.coding.CodingTopicResponse(
                topic.id,
                topic.name,
                topic.normalizedIdentifier,
                count(problem.id)
            )
            from CodingTopic topic
            join topic.problems problem
            where problem.published = true
            group by topic.id, topic.name, topic.normalizedIdentifier
            order by topic.name asc
            """)
    List<CodingTopicResponse> findPublishedTopicCounts();

    @Query("""
            select new com.smartplacement.coding.CodingProblemTopicRow(
                problem.id,
                topic.id,
                topic.name,
                topic.normalizedIdentifier
            )
            from CodingProblem problem
            join problem.topics topic
            where problem.id in :problemIds
              and problem.published = true
            order by problem.id asc, topic.name asc
            """)
    List<CodingProblemTopicRow> findTopicRowsForProblems(
            @Param("problemIds") Collection<Long> problemIds
    );
}
