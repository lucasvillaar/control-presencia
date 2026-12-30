package es.ulpgc.is2.presencia.backend.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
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
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.assertError;
import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.json;
import static org.junit.jupiter.api.Assertions.*;

class PresenceHttpServerTest {
    private static final String CLOCK_EVENTS = "/api/people/P001/clock-events";
    private static final String ENTRY = "{\"type\":\"IN\"}";
    private static final String EXIT = "{\"type\":\"OUT\"}";

    @TempDir
    Path folder;

    private PresenceHttpServer server;
    private HttpTestClient client;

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
        HttpResponse<String> response = client.post(CLOCK_EVENTS, ENTRY);

        JsonNode event = json(response);
        assertEquals(201, response.statusCode());
        assertEquals("P001", event.get("personId").asText());
        assertEquals("IN", event.get("type").asText());
        assertEquals("2026-01-09T08:00", event.get("timestamp").asText());
    }

    @Test
    void answersConflictWhenTheEventIsIncoherent() throws Exception {
        assertError(409, "cannot clock out", client.post(CLOCK_EVENTS, EXIT));

        client.post(CLOCK_EVENTS, ENTRY);
        assertError(409, "already clocked in", client.post(CLOCK_EVENTS, ENTRY));
    }

    @Test
    void answersNotFoundForAnUnknownPersonOrPath() throws Exception {
        assertError(404, "Person not found", client.post("/api/people/P999/clock-events", ENTRY));
        assertError(404, "Endpoint not found", client.post("/api/unknown", ENTRY));
    }

    @Test
    void answersBadRequestWhenTheBodyIsNotValid() throws Exception {
        assertError(400, "cannot be empty", client.post(CLOCK_EVENTS, ""));
        assertError(400, "cannot be empty", client.post(CLOCK_EVENTS, "null"));
        assertError(400, "Malformed JSON", client.post(CLOCK_EVENTS, "{type"));
        assertError(400, "Malformed JSON", client.post(CLOCK_EVENTS, "{\"type\":\"LUNCH\"}"));
        assertError(400, "type is required", client.post(CLOCK_EVENTS, "{}"));
    }

    @Test
    void answersMethodNotAllowedOnAKnownPath() throws Exception {
        assertError(405, "Method not allowed", client.post("/api/people", "{}"));
    }

    @Test
    void doesNotRevealTheDetailsOfAnInternalError() throws Exception {
        server.stop();
        start(new PresenceHttpServer(List.of(Route.of("GET", "/api/broken", 200, request -> {
            throw new IllegalStateException("secret detail");
        }))));

        HttpResponse<String> response = client.get("/api/broken");

        assertError(500, "Internal server error", response);
        assertFalse(response.body().contains("secret"));
    }

    private void start(PresenceHttpServer newServer) throws IOException {
        server = newServer;
        client = new HttpTestClient(server.start(0));
    }
}
