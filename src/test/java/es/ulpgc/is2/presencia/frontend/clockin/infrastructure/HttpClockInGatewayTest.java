package es.ulpgc.is2.presencia.frontend.clockin.infrastructure;

import es.ulpgc.is2.presencia.backend.BackendApplication;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientClockEvent;
import es.ulpgc.is2.presencia.frontend.clockin.application.model.ClientPerson;
import es.ulpgc.is2.presencia.frontend.clockin.infrastructure.http.HttpClockInGateway;
import es.ulpgc.is2.presencia.frontend.shared.application.BackendException;
import es.ulpgc.is2.presencia.frontend.shared.infrastructure.BackendClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Checks that both sides of the HTTP contract understand each other. */
class HttpClockInGatewayTest {
    @TempDir
    Path folder;

    private PresenceHttpServer server;
    private HttpClockInGateway gateway;

    @BeforeEach
    void setUp() throws IOException {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        new SqlitePersonRepository(database).save(new Person("P001", "Persona Uno", "Equipo A"));
        server = BackendApplication.createServer(database, Clock.fixed(Instant.parse("2026-01-09T08:00:00Z"), ZoneOffset.UTC));
        gateway = new HttpClockInGateway(new BackendClient("http://localhost:" + server.start(0) + "/"));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void listsPeople() {
        assertEquals(List.of(new ClientPerson("P001", "Persona Uno", "Equipo A")), gateway.listPeople());
    }

    @Test
    void clocksInAtTheTimeOfTheBackend() {
        assertEquals(new ClientClockEvent("IN", LocalDateTime.of(2026, 1, 9, 8, 0)), gateway.clockIn("P001"));
    }

    @Test
    void explainsWhyTheBackendRejectsAnEvent() {
        BackendException error = assertThrows(BackendException.class, () -> gateway.clockOut("P001"));

        assertEquals("Person P001 cannot clock out without a previous entry", error.getMessage());
    }

    @Test
    void reportsAnUnreachableBackend() {
        server.stop();

        BackendException error = assertThrows(BackendException.class, () -> gateway.listPeople());

        assertTrue(error.getMessage().startsWith("Cannot reach the backend"), error.getMessage());
    }
}
