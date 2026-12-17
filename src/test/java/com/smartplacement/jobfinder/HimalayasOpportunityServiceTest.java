package com.smartplacement.jobfinder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class HimalayasOpportunityServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-17T00:00:00Z");
    private static final String BASE_URL = "https://himalayas.test";

    @Test
    void appliesCountryEntryLevelInternshipAndPageFiltersAndMapsUniqueUnexpiredJobs() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL
                        + "/jobs/api/search?q=Java%20Developer%20SQL&country=IN"
                + "&seniority=Entry-level&employment_type=Intern&sort=recent&page=2"))
                .andRespond(withSuccess("""
                        {
                          "limit": 20,
                          "totalCount": 4,
                          "jobs": [
                            {
                              "guid": "job-1",
                              "title": "Internship Trainee",
                              "companyName": "Acme",
                              "employmentType": "Intern",
                              "applicationLink": "https://apply.example/jobs/1?ref=a%%2Fb",
                              "seniority": ["Entry-level"],
                              "minSalary": 12000,
                              "currency": "INR",
                              "pubDate": %d,
                              "expiryDate": %d,
                              "locationRestrictions": ["India"]
                            },
                            {
                              "guid": "job-1",
                              "title": "Duplicate",
                              "employmentType": "Intern",
                              "applicationLink": "https://apply.example/jobs/duplicate"
                            },
                            {
                              "guid": "expired",
                              "title": "Expired",
                              "employmentType": "Intern",
                              "applicationLink": "https://apply.example/jobs/expired",
                              "expiryDate": %d
                            },
                            {
                              "guid": "job-2",
                              "title": "Optional fields missing",
                              "employmentType": "Intern",
                              "applicationLink": "https://apply.example/jobs/2"
                            },
                            {
                              "guid": "job-3",
                              "title": "Not an internship",
                              "employmentType": "Full Time",
                              "applicationLink": "https://apply.example/jobs/3"
                            },
                            {
                              "guid": "unsafe",
                              "title": "Unsafe link",
                              "employmentType": "Intern",
                              "applicationLink": "javascript:alert(1)"
                            }
                          ]
                        }
                        """.formatted(
                        NOW.minusSeconds(3600).getEpochSecond(),
                        NOW.plusSeconds(86400).getEpochSecond(),
                        NOW.minusSeconds(1).getEpochSecond()), MediaType.APPLICATION_JSON));
        HimalayasOpportunityService service = service(builder);

        ExternalOpportunitySearchResponse response = service.search(
                "Java Developer",
                "SQL",
                "in",
                ExternalOpportunityExperience.ENTRY_LEVEL,
                ExternalOpportunityType.INTERNSHIP,
                2);

        assertEquals(2, response.jobs().size());
        assertEquals(2, response.page());
        assertEquals(20, response.pageSize());
        assertEquals(4, response.totalCount());
        assertEquals("Himalayas", response.source());
        ExternalOpportunityResponse mapped = response.jobs().getFirst();
        assertEquals("job-1", mapped.providerId());
        assertEquals("Acme", mapped.company());
        assertEquals("Intern", mapped.employmentType());
        assertEquals("https://apply.example/jobs/1?ref=a%2Fb", mapped.applicationLink());
        assertEquals("INR", mapped.currency());
        assertEquals("India", mapped.locationRestrictions().getFirst());
        assertEquals(NOW.minusSeconds(3600), mapped.publishedAt());
        ExternalOpportunityResponse missingOptionalFields = response.jobs().get(1);
        assertNull(missingOptionalFields.company());
        assertNull(missingOptionalFields.minSalary());
        assertNull(missingOptionalFields.publishedAt());
        assertTrue(missingOptionalFields.locationRestrictions().isEmpty());
        server.verify();
    }

    @Test
    void keepsFresherSearchDistinctFromEntryLevelAndDoesNotFilterJobsAsInternships() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL
                        + "/jobs/api/search?q=Python%20Developer%20fresher&country=IN"
                        + "&sort=recent&page=1"))
                .andRespond(withSuccess("""
                        {"jobs": [], "totalCount": 0}
                        """, MediaType.APPLICATION_JSON));

        ExternalOpportunitySearchResponse response = service(builder).search(
                "Python Developer",
                "",
                "IN",
                ExternalOpportunityExperience.FRESHER,
                ExternalOpportunityType.ANY,
                1);

        assertTrue(response.jobs().isEmpty());
        assertEquals(0, response.totalCount());
        server.verify();
    }

    @Test
    void excludesInternshipsFromJobOnlyResultsWithoutInventingProviderFilters() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL
                        + "/jobs/api/search?q=Backend%20Developer&country=IN&sort=recent&page=1"))
                .andRespond(withSuccess("""
                        {
                          "jobs": [
                            {"guid":"job","title":"Engineer","employmentType":"Full Time",
                             "applicationLink":"https://apply.example/job"},
                            {"guid":"intern","title":"Intern","employmentType":"Intern",
                             "applicationLink":"https://apply.example/intern"},
                            {"guid":"unknown","title":"Unknown type",
                             "applicationLink":"https://apply.example/unknown"}
                          ]
                        }
                        """, MediaType.APPLICATION_JSON));

        ExternalOpportunitySearchResponse response = service(builder).search(
                "Backend Developer",
                "",
                "IN",
                ExternalOpportunityExperience.ANY,
                ExternalOpportunityType.JOB,
                1);

        assertEquals(1, response.jobs().size());
        assertEquals("job", response.jobs().getFirst().providerId());
        server.verify();
    }

    @Test
    void returnsSafeErrorsForMalformedResponsesRateLimitsAndProviderFailures() {
        assertProviderError(
                withSuccess("{malformed", MediaType.APPLICATION_JSON),
                HttpStatus.BAD_GATEWAY,
                "private provider detail");
        assertProviderError(
                withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("private rate limit detail"),
                HttpStatus.SERVICE_UNAVAILABLE,
                "private rate limit detail");
        assertProviderError(
                withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("private provider detail"),
                HttpStatus.SERVICE_UNAVAILABLE,
                "private provider detail");
    }

    @Test
    void reportsProviderTimeoutWithoutLeakingTheCause() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL
                        + "/jobs/api/search?q=Software%20Engineer&country=IN&sort=recent&page=1"))
                .andRespond(request -> {
                    throw new ResourceAccessException("private timeout detail", new SocketTimeoutException());
                });

        HimalayasProviderException exception = assertThrows(
                HimalayasProviderException.class,
                () -> service(builder).search(
                        "Software Engineer",
                        "",
                        "IN",
                        ExternalOpportunityExperience.ANY,
                        ExternalOpportunityType.ANY,
                        1));

        assertEquals(HttpStatus.GATEWAY_TIMEOUT, exception.getStatus());
        assertFalse(exception.getMessage().contains("private"));
        server.verify();
    }

    private void assertProviderError(
            org.springframework.test.web.client.ResponseCreator responseCreator,
            HttpStatus expectedStatus,
            String privateText) {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(BASE_URL
                        + "/jobs/api/search?q=Software%20Engineer&country=IN&sort=recent&page=1"))
                .andRespond(responseCreator);

        HimalayasProviderException exception = assertThrows(
                HimalayasProviderException.class,
                () -> service(builder).search(
                        "Software Engineer",
                        "",
                        "IN",
                        ExternalOpportunityExperience.ANY,
                        ExternalOpportunityType.ANY,
                        1));

        assertEquals(expectedStatus, exception.getStatus());
        assertFalse(exception.getMessage().contains(privateText));
        server.verify();
    }

    private HimalayasOpportunityService service(RestClient.Builder builder) {
        return new HimalayasOpportunityService(
                new HimalayasApiClient(builder.build(), JsonMapper.builder().build()),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
