package com.smartplacement.coding;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(
        prefix = "app.coding.execution",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
public class PistonRestClient implements PistonExecutionClient {

    private static final int MAX_RESPONSE_BYTES = 4_194_304;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public PistonRestClient(
            @Qualifier("pistonHttpRestClient") RestClient pistonRestClient,
            ObjectMapper objectMapper) {
        this.restClient = pistonRestClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public PistonExecutionResult execute(PistonExecutionRequest request) {
        try {
            return restClient.post()
                    .uri("/api/v2/execute")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(toPistonJson(request))
                    .exchange((clientRequest, response) -> {
                        if (response.getStatusCode().value() == HttpStatus.BAD_REQUEST.value()) {
                            throw new PistonRequestRejectedException();
                        }
                        if (!response.getStatusCode().is2xxSuccessful()) {
                            throw new PistonUnavailableException();
                        }
                        try {
                            byte[] responseBody = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
                            if (responseBody.length > MAX_RESPONSE_BYTES) {
                                throw new PistonUnavailableException();
                            }
                            return objectMapper.readerFor(PistonExecutionResult.class)
                                    .without(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                                    .readValue(responseBody);
                        } catch (IOException | JacksonException exception) {
                            throw new PistonUnavailableException(exception);
                        }
                    });
        } catch (PistonUnavailableException exception) {
            throw exception;
        } catch (RestClientException exception) {
            if (isTimeout(exception)) {
                throw new PistonExecutionTimeoutException();
            }
            throw new PistonUnavailableException(exception);
        }
    }

    private Map<String, Object> toPistonJson(PistonExecutionRequest request) {
        List<Map<String, String>> files = request.files().stream()
                .map(file -> Map.of("name", file.name(), "content", file.content()))
                .toList();
        return Map.of(
                "language", request.language(),
                "version", request.version(),
                "files", files,
                "stdin", request.stdin(),
                "compile_timeout", request.compileTimeoutMs(),
                "run_timeout", request.runTimeoutMs(),
                "compile_memory_limit", request.compileMemoryLimitBytes(),
                "run_memory_limit", request.runMemoryLimitBytes()
        );
    }

    private boolean isTimeout(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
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
