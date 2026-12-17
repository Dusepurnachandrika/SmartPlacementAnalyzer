package com.smartplacement.jobfinder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

@Service
public class HimalayasOpportunityService {

    private static final String SOURCE = "Himalayas";

    private final HimalayasApiClient apiClient;
    private final Clock clock;

    @Autowired
    public HimalayasOpportunityService(HimalayasApiClient apiClient) {
        this(apiClient, Clock.systemUTC());
    }

    HimalayasOpportunityService(HimalayasApiClient apiClient, Clock clock) {
        this.apiClient = apiClient;
        this.clock = clock;
    }

    public ExternalOpportunitySearchResponse search(
            String role,
            String skills,
            String country,
            ExternalOpportunityExperience experience,
            ExternalOpportunityType opportunityType,
            int page) {
        String query = role.trim();
        if (!skills.isBlank()) {
            query += " " + skills.trim();
        }
        if (experience == ExternalOpportunityExperience.FRESHER) {
            query += " fresher";
        }

        String seniority = experience == ExternalOpportunityExperience.ENTRY_LEVEL
                ? "Entry-level"
                : null;
        String employmentType = opportunityType == ExternalOpportunityType.INTERNSHIP
                ? "Intern"
                : null;
        JsonNode providerResponse = apiClient.search(
                query,
                country.toUpperCase(Locale.ROOT),
                seniority,
                employmentType,
                page);

        List<ExternalOpportunityResponse> jobs = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        for (JsonNode job : providerResponse.path("jobs")) {
            if (!job.isObject()) {
                continue;
            }
            String providerId = text(job, "guid");
            String title = text(job, "title");
            String applicationLink = rawText(job, "applicationLink");
            String employment = text(job, "employmentType");
            if (providerId == null
                    || title == null
                    || applicationLink == null
                    || !isSafeApplicationLink(applicationLink)
                    || !matchesOpportunityType(employment, opportunityType)
                    || isExpired(job.path("expiryDate"), clock.instant())
                    || !seenIds.add(providerId)) {
                continue;
            }

            jobs.add(new ExternalOpportunityResponse(
                    providerId,
                    title,
                    text(job, "companyName"),
                    applicationLink,
                    SOURCE,
                    employment,
                    textList(job.path("seniority")),
                    decimal(job.path("minSalary")),
                    decimal(job.path("maxSalary")),
                    text(job, "currency"),
                    text(job, "salaryPeriod"),
                    instant(job.path("pubDate")),
                    textList(job.path("locationRestrictions"))));
        }

        int providerPageSize = positiveInt(providerResponse.path("limit"), jobs.size());
        int totalCount = nonNegativeInt(providerResponse.path("totalCount"), jobs.size());
        return new ExternalOpportunitySearchResponse(
                List.copyOf(jobs),
                page,
                providerPageSize,
                totalCount,
                SOURCE);
    }

    private boolean matchesOpportunityType(String employmentType, ExternalOpportunityType type) {
        if (type == ExternalOpportunityType.ANY) {
            return true;
        }
        if (employmentType == null) {
            return false;
        }
        boolean internship = employmentType.toLowerCase(Locale.ROOT).startsWith("intern");
        return type == ExternalOpportunityType.INTERNSHIP ? internship : !internship;
    }

    private boolean isSafeApplicationLink(String link) {
        try {
            URI uri = URI.create(link);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private boolean isExpired(JsonNode expiry, Instant now) {
        if (expiry == null || expiry.isNull() || expiry.isMissingNode()) {
            return false;
        }
        Instant expiryInstant = instant(expiry);
        return expiryInstant == null || !expiryInstant.isAfter(now);
    }

    private Instant instant(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            try {
                return Instant.ofEpochSecond(node.asLong());
            } catch (DateTimeException exception) {
                return null;
            }
        }
        if (node.isString()) {
            try {
                return Instant.parse(node.asString());
            } catch (DateTimeParseException exception) {
                return null;
            }
        }
        return null;
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        String text = value.asString().trim();
        return text.isEmpty() ? null : text;
    }

    private String rawText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || !value.isString()) {
            return null;
        }
        String text = value.asString();
        return text.isBlank() ? null : text;
    }

    private List<String> textList(JsonNode node) {
        if (node == null || !node.isArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonNode value : node) {
            if (value.isString() && !value.asString().isBlank()) {
                values.add(value.asString().trim());
            }
        }
        return List.copyOf(values);
    }

    private BigDecimal decimal(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        try {
            if (node.isNumber()) {
                return node.decimalValue();
            }
            if (node.isString() && !node.asString().isBlank()) {
                return new BigDecimal(node.asString());
            }
        } catch (NumberFormatException exception) {
            return null;
        }
        return null;
    }

    private int positiveInt(JsonNode node, int fallback) {
        return node != null && node.canConvertToInt() && node.asInt() > 0
                ? node.asInt()
                : fallback;
    }

    private int nonNegativeInt(JsonNode node, int fallback) {
        return node != null && node.canConvertToInt() && node.asInt() >= 0
                ? node.asInt()
                : fallback;
    }
}
