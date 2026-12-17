package com.smartplacement.jobfinder;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class HimalayasApiClient {

    private static final int MAX_RESPONSE_BYTES = 2_097_152;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public HimalayasApiClient(
            @Qualifier("himalayasRestClient") RestClient restClient,
            ObjectMapper objectMapper) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    public JsonNode search(
            String query,
            String country,
            String seniority,
            String employmentType,
            int page) {
        try {
            return restClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder.path("/jobs/api/search")
                                .queryParam("q", query)
                                .queryParam("country", country);
                        if (seniority != null) {
                            builder.queryParam("seniority", seniority);
                        }
                        if (employmentType != null) {
                            builder.queryParam("employment_type", employmentType);
                        }
                        return builder.queryParam("sort", "recent")
                                .queryParam("page", page)
                                .build();
                    })
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange((request, response) -> {
                        if (response.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value()) {
                            throw new HimalayasProviderException(
                                    HttpStatus.SERVICE_UNAVAILABLE,
                                    "Himalayas is temporarily rate-limiting requests. Please retry shortly.");
                        }
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw providerFailure(response.getStatusCode().is5xxServerError()
                                    ? HttpStatus.SERVICE_UNAVAILABLE
                                    : HttpStatus.BAD_GATEWAY);
                        }
                        try {
                            byte[] body = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
                            if (body.length > MAX_RESPONSE_BYTES) {
                                throw providerFailure(HttpStatus.BAD_GATEWAY);
                            }
                            JsonNode root = objectMapper.readTree(body);
                            if (root == null || !root.isObject() || !root.path("jobs").isArray()) {
                                throw providerFailure(HttpStatus.BAD_GATEWAY);
                            }
                            return root;
                        } catch (IOException | JacksonException exception) {
                            throw new HimalayasProviderException(
                                    HttpStatus.BAD_GATEWAY,
                                    "Himalayas returned an invalid response.",
                                    exception);
                        }
                    });
        } catch (HimalayasProviderException exception) {
            throw exception;
        } catch (RestClientException exception) {
            if (isTimeout(exception)) {
                throw new HimalayasProviderException(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "Himalayas did not respond in time. Please retry.",
                        exception);
            }
            throw new HimalayasProviderException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Himalayas is temporarily unavailable. Please retry shortly.",
                    exception);
        }
    }

    private HimalayasProviderException providerFailure(HttpStatus status) {
        if (status == HttpStatus.BAD_GATEWAY) {
            return new HimalayasProviderException(
                    status,
                    "Himalayas returned an invalid response.");
        }
        return new HimalayasProviderException(
                status,
                "Himalayas is temporarily unavailable. Please retry shortly.");
    }

    private boolean isTimeout(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException
                    || cause instanceof java.util.concurrent.TimeoutException) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return exception.getMessage() != null
                && exception.getMessage().toLowerCase(Locale.ROOT).contains("timed out");
    }
}
