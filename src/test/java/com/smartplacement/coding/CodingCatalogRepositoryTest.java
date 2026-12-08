package com.smartplacement.coding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smartplacement.common.response.PageResponse;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:coding-catalog-repository;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.show-sql=false",
        "spring.flyway.enabled=false"
})
@Import(CodingCatalogService.class)
class CodingCatalogRepositoryTest {

    @Autowired
    private CodingCatalogService codingCatalogService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void insertCatalogFixtures() {
        jdbcTemplate.update(
                "INSERT INTO coding_topics (name, normalized_identifier) VALUES (?, ?)",
                "Arrays",
                "arrays"
        );
        jdbcTemplate.update(
                "INSERT INTO coding_topics (name, normalized_identifier) VALUES (?, ?)",
                "Searching",
                "searching"
        );

        insertProblem("Alpha Search", "alpha-search", "EASY", "LEETCODE", true);
        insertProblem("Beta Array", "beta-array", "MEDIUM", "CUSTOM", true);
        insertProblem("Hidden Problem", "hidden-problem", "HARD", "CUSTOM", false);

        Long arraysId = topicId("arrays");
        Long searchingId = topicId("searching");
        Long alphaId = problemId("alpha-search");
        Long betaId = problemId("beta-array");
        jdbcTemplate.update(
                "INSERT INTO coding_problem_topics (problem_id, topic_id) VALUES (?, ?)",
                alphaId,
                searchingId
        );
        jdbcTemplate.update(
                "INSERT INTO coding_problem_topics (problem_id, topic_id) VALUES (?, ?)",
                betaId,
                arraysId
        );

        insertExample(alphaId, 2, "second input", "second output");
        insertExample(alphaId, 1, "first input", "first output");
        insertHint(alphaId, 2, "Second hint");
        insertHint(alphaId, 1, "First hint");
    }

    @Test
    void paginatesAndCombinesSearchDifficultyPlatformAndTopicFilters() {
        PageResponse<CodingProblemSummaryResponse> firstPage =
                codingCatalogService.searchProblems(null, null, null, null, 0, 1);
        assertEquals(2, firstPage.totalElements());
        assertEquals(1, firstPage.content().size());
        assertTrue(firstPage.hasNext());

        PageResponse<CodingProblemSummaryResponse> filtered =
                codingCatalogService.searchProblems("alpha", "easy", "leetcode", "searching", 0, 10);
        assertEquals(1, filtered.totalElements());
        assertEquals("alpha-search", filtered.content().getFirst().slug());
        assertEquals("Searching", filtered.content().getFirst().topics().getFirst().name());

        PageResponse<CodingProblemSummaryResponse> unrelatedTopic =
                codingCatalogService.searchProblems(null, null, null, "arrays", 0, 10);
        assertEquals(List.of("beta-array"), unrelatedTopic.content().stream()
                .map(CodingProblemSummaryResponse::slug)
                .toList());
        assertFalse(unrelatedTopic.content().stream().anyMatch(problem -> problem.slug().equals("alpha-search")));
    }

    @Test
    void exposesPublishedTopicsAndLoadsDetailCollectionsInOrder() {
        List<CodingTopicResponse> topics = codingCatalogService.getTopics();
        assertEquals(2, topics.size());
        assertEquals(1L, topics.getFirst().problemCount());

        CodingProblemDetailResponse detail = codingCatalogService.getProblem("alpha-search");
        assertEquals("Alpha Search", detail.title());
        assertEquals("Searching", detail.topics().getFirst().name());
        assertEquals(List.of("first input", "second input"),
                detail.examples().stream().map(CodingProblemExampleResponse::input).toList());
        assertEquals(List.of("First hint", "Second hint"),
                detail.hints().stream().map(CodingProblemHintResponse::text).toList());
        assertTrue(detail.published());
    }

    private void insertProblem(String title, String slug, String difficulty, String platform, boolean published) {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        jdbcTemplate.update("""
                INSERT INTO coding_problems (
                    title, slug, statement, difficulty, platform_reference, external_url,
                    constraints_text, input_description, output_description, is_published,
                    created_at, updated_at
                )
                VALUES (?, ?, 'Original statement', ?, ?, NULL, 'Constraints', 'Input', 'Output', ?, ?, ?)
                """,
                title,
                slug,
                difficulty,
                platform,
                published,
                now,
                now
        );
    }

    private void insertExample(Long problemId, int order, String input, String output) {
        jdbcTemplate.update("""
                INSERT INTO coding_problem_examples (
                    problem_id, example_order, input_text, expected_output
                )
                VALUES (?, ?, ?, ?)
                """,
                problemId,
                order,
                input,
                output
        );
    }

    private void insertHint(Long problemId, int order, String text) {
        jdbcTemplate.update("""
                INSERT INTO coding_problem_hints (problem_id, hint_order, hint_text)
                VALUES (?, ?, ?)
                """,
                problemId,
                order,
                text
        );
    }

    private Long topicId(String slug) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM coding_topics WHERE normalized_identifier = ?",
                Long.class,
                slug
        );
    }

    private Long problemId(String slug) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM coding_problems WHERE slug = ?",
                Long.class,
                slug
        );
    }
}
