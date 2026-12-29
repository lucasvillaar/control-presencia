package es.ulpgc.is2.presencia.backend.infrastructure.web;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

/** What a route needs to know about an HTTP request. */
public final class Request {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String pathParameter;
    private final byte[] body;

    Request(String pathParameter, byte[] body) {
        this.pathParameter = pathParameter;
        this.body = body;
    }

    /** Value of the placeholder of the path, or null when it has none. */
    public String pathParameter() {
        return pathParameter;
    }

    public <T> T bodyAs(Class<T> type) throws IOException {
        T value = body.length > 0 ? MAPPER.readValue(body, type) : null;
        if (value == null) {
            throw new IllegalArgumentException("Request body cannot be empty");
        }
        return value;
    }
}
