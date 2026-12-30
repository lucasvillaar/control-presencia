package es.ulpgc.is2.presencia.backend.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import es.ulpgc.is2.presencia.backend.BackendApplication;
import es.ulpgc.is2.presencia.backend.domain.Assignee;
import es.ulpgc.is2.presencia.backend.domain.ContinuousSchedule;
import es.ulpgc.is2.presencia.backend.domain.Period;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.domain.ScheduleAssignment;
import es.ulpgc.is2.presencia.backend.domain.TimeSlot;
import es.ulpgc.is2.presencia.backend.domain.WorkingDays;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteScheduleRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Set;

import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.assertError;
import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.json;
import static org.junit.jupiter.api.Assertions.*;

class QueryRoutesTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);
    private static final String ATTENDANCE = "/api/people/P001/attendance";

    @TempDir
    Path folder;

    private PresenceHttpServer server;
    private HttpTestClient client;

    @BeforeEach
    void setUp() throws IOException {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        SqlitePersonRepository people = new SqlitePersonRepository(database);
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        people.save(new Person("P002", "Persona Dos", "Equipo B"));
        new SqliteScheduleRepository(database).save(new ContinuousSchedule("H1", "Oficina",
                new WorkingDays(Set.of(DayOfWeek.FRIDAY)), new TimeSlot(LocalTime.of(8, 0), LocalTime.of(15, 0))));
        new SqliteScheduleAssignmentRepository(database).save(new ScheduleAssignment(
                "A1", "H1", new Assignee.Team("Equipo A"), Period.startingOn(FRIDAY)));
        server = BackendApplication.createServer(database, Clock.fixed(Instant.parse("2026-01-09T08:20:00Z"), ZoneOffset.UTC));
        client = new HttpTestClient(server.start(0));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void listsPeopleInAlphabeticalOrder() throws Exception {
        JsonNode people = json(client.get("/api/people"));

        assertEquals(2, people.size());
        assertEquals("P002", people.get(0).get("id").asText());
        assertEquals("Persona Uno", people.get(1).get("name").asText());
        assertEquals("Equipo A", people.get(1).get("team").asText());
    }

    @Test
    void showsTheDayOfAPersonAfterClockingIn() throws Exception {
        client.post("/api/people/P001/clock-events", "{\"type\":\"IN\"}");

        HttpResponse<String> response = client.get(ATTENDANCE + "?date=2026-01-09");

        JsonNode day = json(response);
        assertEquals(200, response.statusCode());
        assertEquals("LATE", day.get("status").asText());
        assertEquals("Oficina", day.get("schedule").get("name").asText());
        assertEquals("2026-01-09T08:20", day.get("sessions").get(0).get("start").asText());
        assertTrue(day.get("sessions").get(0).get("end").isNull());
        assertEquals(20 * 60, day.get("incidents").get(0).get("deviationSeconds").asLong());
    }

    @Test
    void answersNotFoundWithoutPersonOrSchedule() throws Exception {
        assertError(404, "Person not found", client.get("/api/people/P999/attendance?date=2026-01-09"));
        assertError(404, "no schedule assigned", client.get("/api/people/P002/attendance?date=2026-01-09"));
    }

    @Test
    void answersBadRequestWithoutAValidDate() throws Exception {
        assertError(400, "date is required", client.get(ATTENDANCE));
        assertError(400, "must be a date", client.get(ATTENDANCE + "?date=09-01-2026"));
    }
}
