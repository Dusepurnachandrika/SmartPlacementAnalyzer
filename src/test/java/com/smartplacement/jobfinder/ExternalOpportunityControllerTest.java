package com.smartplacement.jobfinder;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = ExternalOpportunityController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ExternalOpportunityExceptionHandler.class)
class ExternalOpportunityControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HimalayasOpportunityService opportunityService;

    @Test
    void acceptsValidatedFiltersAndReturnsSafeHimalayasDto() throws Exception {
        ExternalOpportunityResponse job = new ExternalOpportunityResponse(
                "stable-guid",
                "Remote Engineer",
                "Example Co",
                "https://apply.example/role?id=7",
                "Himalayas",
                "Full Time",
                List.of("Entry-level"),
                new BigDecimal("50000"),
                new BigDecimal("70000"),
                "USD",
                "annual",
                Instant.parse("2026-12-01T10:00:00Z"),
                List.of("India"));
        when(opportunityService.search(
                "Java Developer",
                "Java, SQL",
                "in",
                ExternalOpportunityExperience.ENTRY_LEVEL,
                ExternalOpportunityType.JOB,
                2))
                .thenReturn(new ExternalOpportunitySearchResponse(List.of(job), 2, 20, 21, "Himalayas"));

        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java Developer")
                        .queryParam("skills", "Java, SQL")
                        .queryParam("country", "in")
                        .queryParam("experience", "ENTRY_LEVEL")
                        .queryParam("opportunityType", "JOB")
                        .queryParam("page", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("Himalayas"))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.jobs[0].title").value("Remote Engineer"))
                .andExpect(jsonPath("$.jobs[0].applicationLink").value("https://apply.example/role?id=7"))
                .andExpect(jsonPath("$.jobs[0].minSalary").value(50000))
                .andExpect(jsonPath("$.jobs[0].locationRestrictions[0]").value("India"));

        verify(opportunityService).search(
                "Java Developer",
                "Java, SQL",
                "in",
                ExternalOpportunityExperience.ENTRY_LEVEL,
                ExternalOpportunityType.JOB,
                2);
    }

    @Test
    void rejectsInvalidSearchCriteriaAndMapsProviderFailuresSafely() throws Exception {
        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", " "))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java")
                        .queryParam("country", "IND"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java")
                        .queryParam("page", "101"))
                .andExpect(status().isBadRequest());

        when(opportunityService.search(
                "Java",
                "",
                "IN",
                ExternalOpportunityExperience.ANY,
                ExternalOpportunityType.ANY,
                1))
                .thenThrow(new HimalayasProviderException(
                        org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,
                        "Himalayas is temporarily unavailable."));

        mockMvc.perform(get("/api/students/me/external-opportunities")
                        .queryParam("role", "Java"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Himalayas is temporarily unavailable."));
    }
}
