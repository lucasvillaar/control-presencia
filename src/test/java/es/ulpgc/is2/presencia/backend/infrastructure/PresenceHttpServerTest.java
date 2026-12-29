package es.ulpgc.is2.presencia.backend.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.ulpgc.is2.presencia.backend.BackendApplication;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;
import es.ulpgc.is2.presencia.backend.infrastructure.web.Route;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PresenceHttpServerTest {
    private static final String CLOCK_EVENTS = "/api/people/P001/clock-events";
    private static final String ENTRY = "{\"type\":\"IN\"}";
    private static final String EXIT = "{\"type\":\"OUT\"}";

    @TempDir
    Path folder;

    private final HttpClient client = HttpClient.newHttpClient();
    private PresenceHttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        new SqlitePersonRepository(database).save(new Person("P001", "Persona Uno", "Equipo A"));
        start(BackendApplication.createServer(database, Clock.fixed(Instant.parse("2026-01-09T08:00:00Z"), ZoneOffset.UTC)));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void recordsAnEntry() throws Exception {
        HttpResponse<String> response = post(CLOCK_EVENTS, ENTRY);

        JsonNode event = new ObjectMapper().readTree(response.body());
        assertEquals(201, response.statusCode());
        assertEquals("P001", event.get("personId").asText());
        assertEquals("IN", event.get("type").asText());
        assertEquals("2026-01-09T08:00", event.get("timestamp").asText());
    }

    @Test
    void answersConflictWhenTheEventIsIncoherent() throws Exception {
        assertError(409, "cannot clock out", post(CLOCK_EVENTS, EXIT));

        post(CLOCK_EVENTS, ENTRY);
        assertError(409, "already clocked in", post(CLOCK_EVENTS, ENTRY));
    }

    @Test
    void answersNotFoundForAnUnknownPersonOrPath() throws Exception {
        assertError(404, "Person not found", post("/api/people/P999/clock-events", ENTRY));
        assertError(404, "Endpoint not found", post("/api/unknown", ENTRY));
    }

    @Test
    void answersBadRequestWhenTheBodyIsNotValid() throws Exception {
        assertError(400, "cannot be empty", post(CLOCK_EVENTS, ""));
        assertError(400, "cannot be empty", post(CLOCK_EVENTS, "null"));
        assertError(400, "Malformed JSON", post(CLOCK_EVENTS, "{type"));
        assertError(400, "Malformed JSON", post(CLOCK_EVENTS, "{\"type\":\"LUNCH\"}"));
        assertError(400, "type is required", post(CLOCK_EVENTS, "{}"));
    }

    @Test
    void answersMethodNotAllowedOnAKnownPath() throws Exception {
        assertError(405, "Method not allowed", send(request(CLOCK_EVENTS).GET()));
    }

    @Test
    void doesNotRevealTheDetailsOfAnInternalError() throws Exception {
        server.stop();
        start(new PresenceHttpServer(List.of(Route.of("GET", "/api/broken", 200, request -> {
            throw new IllegalStateException("secret detail");
        }))));

        HttpResponse<String> response = send(request("/api/broken").GET());

        assertError(500, "Internal server error", response);
        assertFalse(response.body().contains("secret"));
    }

    private void start(PresenceHttpServer newServer) throws IOException {
        server = newServer;
        baseUrl = "http://localhost:" + server.start(0);
    }

    private static void assertError(int status, String message, HttpResponse<String> response) throws IOException {
        assertEquals(status, response.statusCode());
        assertTrue(new ObjectMapper().readTree(response.body()).get("error").asText().contains(message), response.body());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return send(request(path).POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).header("Content-Type", "application/json");
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
