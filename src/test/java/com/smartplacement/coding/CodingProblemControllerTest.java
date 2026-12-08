package com.smartplacement.coding;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartplacement.common.response.PageResponse;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = CodingProblemController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(CodingCatalogExceptionHandler.class)
class CodingProblemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodingCatalogService codingCatalogService;

    @Test
    void listingAcceptsAllCatalogFiltersAndSerializesThePageResponse() throws Exception {
        CodingProblemSummaryResponse summary = new CodingProblemSummaryResponse(
                7L,
                "find-pair",
                "Find a Pair",
                CodingDifficulty.EASY,
                CodingPlatformReference.CUSTOM,
                null,
                List.of(new CodingTopicSummaryResponse(3L, "Arrays", "arrays")),
                LocalDateTime.of(2026, 12, 1, 10, 0),
                LocalDateTime.of(2026, 12, 1, 10, 0)
        );
        when(codingCatalogService.searchProblems("pair", "easy", "custom", "arrays", 0, 1))
                .thenReturn(new PageResponse<>(List.of(summary), 0, 1, 1, 1, false, false));

        mockMvc.perform(get("/api/coding/problems")
                        .queryParam("q", "pair")
                        .queryParam("difficulty", "easy")
                        .queryParam("platform", "custom")
                        .queryParam("topic", "arrays")
                        .queryParam("page", "0")
                        .queryParam("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].slug").value("find-pair"))
                .andExpect(jsonPath("$.content[0].difficulty").value("EASY"))
                .andExpect(jsonPath("$.content[0].topics[0].slug").value("arrays"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));

        verify(codingCatalogService).searchProblems("pair", "easy", "custom", "arrays", 0, 1);
    }

    @Test
    void detailAndTopicEndpointsReturnDtos() throws Exception {
        when(codingCatalogService.getProblem("find-pair")).thenReturn(
                new CodingProblemDetailResponse(
                        7L,
                        "find-pair",
                        "Find a Pair",
                        "An original description.",
                        CodingDifficulty.EASY,
                        CodingPlatformReference.CUSTOM,
                        null,
                        "n <= 100",
                        "A list.",
                        "A pair.",
                        true,
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        LocalDateTime.of(2026, 12, 1, 10, 0),
                        List.of(new CodingTopicSummaryResponse(3L, "Arrays", "arrays")),
                        List.of(new CodingProblemExampleResponse(1, "[1, 2]", "[0, 1]", null)),
                        List.of(new CodingProblemHintResponse(1, "Track seen values."))
                )
        );
        when(codingCatalogService.getTopics())
                .thenReturn(List.of(new CodingTopicResponse(3L, "Arrays", "arrays", 4L)));

        mockMvc.perform(get("/api/coding/problems/find-pair"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statement").value("An original description."))
                .andExpect(jsonPath("$.examples[0].expectedOutput").value("[0, 1]"))
                .andExpect(jsonPath("$.hints[0].text").value("Track seen values."));
        mockMvc.perform(get("/api/coding/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].problemCount").value(4));
    }

    @Test
    void malformedPaginationAndMissingProblemReturnClearClientErrors() throws Exception {
        mockMvc.perform(get("/api/coding/problems").queryParam("page", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid value for query parameter: page"));

        when(codingCatalogService.getProblem("missing"))
                .thenThrow(new CodingProblemNotFoundException("missing"));
        mockMvc.perform(get("/api/coding/problems/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Coding problem was not found: missing"));
    }
}
