package es.ulpgc.is2.presencia.frontend.shared.infrastructure;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import es.ulpgc.is2.presencia.frontend.shared.application.BackendException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

/**
 * Exchanges JSON with the backend. The gateway of each application uses it, so
 * they only say which routes they need. Every failure is a {@link BackendException}.
 */
public class BackendClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final String baseUrl;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public BackendClient(String baseUrl) {
        this.baseUrl = Objects.requireNonNull(baseUrl, "Base URL cannot be null").replaceAll("/+$", "");
    }

    public <T> T get(String path, TypeReference<T> responseType) {
        return send(requestTo(path).GET().build(), responseType);
    }

    public <T> T post(String path, Object body, TypeReference<T> responseType) {
        HttpRequest request = requestTo(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(toJson(body)))
                .build();
        return send(request, responseType);
    }

    private HttpRequest.Builder requestTo(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT);
    }

    private String toJson(Object body) {
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JsonProcessingException e) {
            throw new BackendException("Request could not be serialized", e);
        }
    }

    private <T> T send(HttpRequest request, TypeReference<T> responseType) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new BackendException(errorMessageOf(response));
            }
            return objectMapper.readValue(response.body(), responseType);
        } catch (JsonProcessingException e) {
            throw new BackendException("Unexpected response from the backend", e);
        } catch (IOException e) {
            throw new BackendException("Cannot reach the backend at " + baseUrl, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BackendException("Request interrupted", e);
        }
    }

    private String errorMessageOf(HttpResponse<String> response) {
        String fallback = "Backend returned HTTP " + response.statusCode();
        try {
            return objectMapper.readTree(response.body()).path("error").asText(fallback);
        } catch (JsonProcessingException e) {
            return fallback;
        }
    }
}
