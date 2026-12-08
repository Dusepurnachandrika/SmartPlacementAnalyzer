package com.smartplacement.coding;

import com.smartplacement.common.response.PageResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coding")
public class CodingProblemController {

    private final CodingCatalogService codingCatalogService;

    public CodingProblemController(CodingCatalogService codingCatalogService) {
        this.codingCatalogService = codingCatalogService;
    }

    @GetMapping("/problems")
    public PageResponse<CodingProblemSummaryResponse> getProblems(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String difficulty,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String platform,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return codingCatalogService.searchProblems(q, difficulty, platform, topic, page, size);
    }

    @GetMapping("/problems/{slug}")
    public CodingProblemDetailResponse getProblem(@PathVariable String slug) {
        return codingCatalogService.getProblem(slug);
    }

    @GetMapping("/topics")
    public List<CodingTopicResponse> getTopics() {
        return codingCatalogService.getTopics();
    }
}
