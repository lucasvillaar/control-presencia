package es.ulpgc.is2.presencia.backend.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** What a route needs to know about an HTTP request. */
public final class Request {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String pathParameter;
    private final String query;
    private final byte[] body;

    Request(String pathParameter, String query, byte[] body) {
        this.pathParameter = pathParameter;
        this.query = query != null ? query : "";
        this.body = body;
    }

    /** Value of the placeholder of the path, or null when it has none. */
    public String pathParameter() {
        return pathParameter;
    }

    public LocalDate queryDate(String name) {
        String value = queryParameter(name);
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Parameter " + name + " must be a date such as 2026-01-31");
        }
    }

    public <T> T bodyAs(Class<T> type) throws IOException {
        T value = body.length > 0 ? MAPPER.readValue(body, type) : null;
        if (value == null) {
            throw new IllegalArgumentException("Request body cannot be empty");
        }
        return value;
    }

    private String queryParameter(String name) {
        for (String pair : query.split("&")) {
            if (pair.startsWith(name + "=")) {
                return URLDecoder.decode(pair.substring(name.length() + 1), StandardCharsets.UTF_8);
            }
        }
        throw new IllegalArgumentException("Parameter " + name + " is required");
    }
}
