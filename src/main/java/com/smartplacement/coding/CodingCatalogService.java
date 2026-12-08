package com.smartplacement.coding;

import com.smartplacement.common.response.InvalidPageRequestException;
import com.smartplacement.common.response.PageResponse;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CodingCatalogService {

    private static final int MAX_SEARCH_LENGTH = 100;
    private static final int MAX_PAGE_SIZE = 100;
    private static final Pattern TOPIC_SLUG_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    private final CodingProblemRepository problemRepository;
    private final CodingTopicRepository topicRepository;

    public CodingCatalogService(
            CodingProblemRepository problemRepository,
            CodingTopicRepository topicRepository) {
        this.problemRepository = problemRepository;
        this.topicRepository = topicRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<CodingProblemSummaryResponse> searchProblems(
            String search,
            String difficultyValue,
            String platformValue,
            String topicValue,
            int pageNumber,
            int pageSize) {
        if (pageNumber < 0 || pageSize < 1 || pageSize > MAX_PAGE_SIZE) {
            throw new InvalidPageRequestException();
        }

        String normalizedSearch = normalizeSearch(search);
        CodingDifficulty difficulty = parseDifficulty(difficultyValue);
        CodingPlatformReference platform = parsePlatform(platformValue);
        String topicSlug = normalizeTopicSlug(topicValue);
        Specification<CodingProblem> specification =
                searchSpecification(normalizedSearch, difficulty, platform, topicSlug);
        Page<CodingProblem> problems = problemRepository.findAll(
                specification,
                PageRequest.of(
                        pageNumber,
                        pageSize,
                        Sort.by(Sort.Order.asc("title").ignoreCase(), Sort.Order.asc("id"))
                )
        );
        List<CodingProblemSummaryResponse> content = toSummaries(problems.getContent());
        return PageResponse.of(problems, content);
    }

    @Transactional(readOnly = true)
    public CodingProblemDetailResponse getProblem(String slugValue) {
        String slug = normalizeTopicSlug(slugValue);
        if (slug == null) {
            throw new InvalidCodingCatalogFilterException("slug must be a valid problem slug");
        }
        CodingProblem problem = problemRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> new CodingProblemNotFoundException(slug));
        List<CodingTopicSummaryResponse> topics = problem.getTopics().stream()
                .map(this::toTopicSummary)
                .toList();
        List<CodingProblemExampleResponse> examples = problem.getExamples().stream()
                .map(example -> new CodingProblemExampleResponse(
                        example.getExampleOrder(),
                        example.getInput(),
                        example.getExpectedOutput(),
                        example.getExplanation()
                ))
                .toList();
        List<CodingProblemHintResponse> hints = problem.getHints().stream()
                .map(hint -> new CodingProblemHintResponse(hint.getHintOrder(), hint.getText()))
                .toList();
        return new CodingProblemDetailResponse(
                problem.getId(),
                problem.getSlug(),
                problem.getTitle(),
                problem.getStatement(),
                problem.getDifficulty(),
                problem.getPlatformReference(),
                problem.getExternalUrl(),
                problem.getConstraints(),
                problem.getInputDescription(),
                problem.getOutputDescription(),
                problem.isPublished(),
                problem.getCreatedAt(),
                problem.getUpdatedAt(),
                topics,
                examples,
                hints
        );
    }

    @Transactional(readOnly = true)
    public List<CodingTopicResponse> getTopics() {
        return topicRepository.findPublishedTopicCounts();
    }

    private List<CodingProblemSummaryResponse> toSummaries(List<CodingProblem> problems) {
        if (problems.isEmpty()) {
            return List.of();
        }
        List<Long> problemIds = problems.stream().map(CodingProblem::getId).toList();
        Map<Long, List<CodingTopicSummaryResponse>> topicsByProblem = new LinkedHashMap<>();
        for (CodingProblemTopicRow row : topicRepository.findTopicRowsForProblems(problemIds)) {
            topicsByProblem.computeIfAbsent(row.problemId(), ignored -> new ArrayList<>())
                    .add(new CodingTopicSummaryResponse(row.topicId(), row.topicName(), row.topicSlug()));
        }
        return problems.stream()
                .map(problem -> new CodingProblemSummaryResponse(
                        problem.getId(),
                        problem.getSlug(),
                        problem.getTitle(),
                        problem.getDifficulty(),
                        problem.getPlatformReference(),
                        problem.getExternalUrl(),
                        topicsByProblem.getOrDefault(problem.getId(), List.of()),
                        problem.getCreatedAt(),
                        problem.getUpdatedAt()
                ))
                .toList();
    }

    private Specification<CodingProblem> searchSpecification(
            String search,
            CodingDifficulty difficulty,
            CodingPlatformReference platform,
            String topicSlug) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.isTrue(root.get("published")));
            if (search != null) {
                String searchPattern = "%" + escapeLike(search.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("title")),
                        searchPattern,
                        '\\'
                ));
            }
            if (difficulty != null) {
                predicates.add(criteriaBuilder.equal(root.get("difficulty"), difficulty));
            }
            if (platform != null) {
                predicates.add(criteriaBuilder.equal(root.get("platformReference"), platform));
            }
            if (topicSlug != null) {
                Subquery<Long> topicProblemIds = query.subquery(Long.class);
                Root<CodingTopic> topic = topicProblemIds.from(CodingTopic.class);
                Join<CodingTopic, CodingProblem> topicProblem = topic.join("problems");
                topicProblemIds.select(topicProblem.get("id"))
                        .where(
                                criteriaBuilder.equal(topic.get("normalizedIdentifier"), topicSlug),
                                criteriaBuilder.equal(topicProblem.get("id"), root.get("id"))
                        );
                predicates.add(criteriaBuilder.exists(topicProblemIds));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String normalizeSearch(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String normalized = search.trim();
        if (normalized.length() > MAX_SEARCH_LENGTH) {
            throw new InvalidCodingCatalogFilterException(
                    "search must be at most " + MAX_SEARCH_LENGTH + " characters"
            );
        }
        return normalized;
    }

    private CodingDifficulty parseDifficulty(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CodingDifficulty.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidCodingCatalogFilterException("difficulty must be EASY, MEDIUM, or HARD");
        }
    }

    private CodingPlatformReference parsePlatform(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return CodingPlatformReference.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new InvalidCodingCatalogFilterException(
                    "platform must be LEETCODE, GEEKSFORGEEKS, CODEFORCES, HACKERRANK, or CUSTOM"
            );
        }
    }

    private String normalizeTopicSlug(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 80 || !TOPIC_SLUG_PATTERN.matcher(normalized).matches()) {
            throw new InvalidCodingCatalogFilterException("topic must be a valid topic slug");
        }
        return normalized;
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private CodingTopicSummaryResponse toTopicSummary(CodingTopic topic) {
        return new CodingTopicSummaryResponse(
                topic.getId(),
                topic.getName(),
                topic.getNormalizedIdentifier()
        );
    }
}
