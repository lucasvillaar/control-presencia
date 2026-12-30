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

/** The person clocks in at 16:00, but really worked from 08:20 to 15:00. */
class ReviewRoutesTest {
    private static final String PERSON = "/api/people/P001";
    private static final String SIGNED = "\"reason\": \"Motivo\", \"author\": \"Persona Responsable\"}";
    private static final String WORKED = """
            [{"type": "IN", "timestamp": "2026-01-09T08:20"}, {"type": "OUT", "timestamp": "2026-01-09T15:00"}]""";

    @TempDir
    Path folder;

    private PresenceHttpServer server;
    private HttpTestClient client;

    @BeforeEach
    void setUp() throws IOException {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        new SqlitePersonRepository(database).save(new Person("P001", "Persona Uno", "Equipo A"));
        new SqliteScheduleRepository(database).save(new ContinuousSchedule("H1", "Oficina",
                new WorkingDays(Set.of(DayOfWeek.FRIDAY)), new TimeSlot(LocalTime.of(8, 0), LocalTime.of(15, 0))));
        new SqliteScheduleAssignmentRepository(database).save(new ScheduleAssignment(
                "A1", "H1", new Assignee.Individual("P001"), Period.startingOn(LocalDate.of(2026, 1, 1))));
        server = BackendApplication.createServer(database, Clock.fixed(Instant.parse("2026-01-09T16:00:00Z"), ZoneOffset.UTC));
        client = new HttpTestClient(server.start(0));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void replacesAWrongEventAndKeepsItInTheCorrection() throws Exception {
        String wrong = clockIn();
        assertEquals(wrong, json(client.get(PERSON + "/clock-events")).get(0).get("id").asText());

        assertEquals(201, correct("\"" + wrong + "\"", WORKED).statusCode());

        JsonNode events = json(client.get(PERSON + "/clock-events"));
        assertEquals(2, events.size());
        assertEquals("2026-01-09T08:20", events.get(0).get("timestamp").asText());
        assertEquals("MANUAL_CORRECTION", events.get(0).get("origin").asText());
        JsonNode correction = json(client.get(PERSON + "/corrections")).get(0);
        assertEquals(wrong, correction.get("voided").get(0).get("id").asText());
        assertEquals("Persona Responsable", correction.get("author").asText());
        assertEquals("LATE", attendance().get("status").asText());
    }

    @Test
    void rejectsAnInvalidCorrectionWithoutChangingTheEvents() throws Exception {
        String entry = clockIn();

        assertError(409, "is not in the log", correct("\"unknown\"", "[]"));
        assertError(409, "already clocked in", correct("", "[{\"type\": \"IN\", \"timestamp\": \"2026-01-09T08:20\"}]"));
        assertError(400, "in the future", correct("\"" + entry + "\"", WORKED.replace("T15:00", "T17:00")));
        assertError(400, "must void or add", correct("", "[]"));
        assertError(400, "reason is required", client.post(PERSON + "/corrections",
                "{\"voidedEventIds\": [\"" + entry + "\"], \"author\": \"Persona Responsable\"}"));
        assertError(404, "Person not found", client.get("/api/people/P999/clock-events"));

        assertEquals(entry, json(client.get(PERSON + "/clock-events")).get(0).get("id").asText());
        assertEquals(0, json(client.get(PERSON + "/corrections")).size());
    }

    @Test
    void justifiesAnIncidentWithoutHidingIt() throws Exception {
        correct("", WORKED);

        HttpResponse<String> justified = justify("LATE_ARRIVAL");

        assertEquals(201, justified.statusCode());
        assertTrue(json(justified).get("justified").asBoolean());
        JsonNode day = attendance();
        assertEquals("LATE", day.get("status").asText());
        assertEquals("Motivo", day.get("incidents").get(0).get("justifications").get(0).get("reason").asText());
    }

    @Test
    void rejectsJustifyingAnIncidentThatDidNotHappen() throws Exception {
        correct("", WORKED);

        assertEquals(404, justify("ABSENCE").statusCode());
        assertError(400, "Malformed JSON", justify("OTHER"));
        assertError(400, "type and slot are required", client.post(PERSON + "/justifications", "{" + SIGNED));
    }

    @Test
    void addsAHolidayThatFreesTheDay() throws Exception {
        assertEquals(1, attendance().get("slots").size());

        assertEquals(201, addHoliday("\"2026-01-09\"").statusCode());

        assertEquals(0, attendance().get("slots").size());
        assertEquals("Fiesta local", json(client.get("/api/holidays")).get(0).get("name").asText());
        assertError(409, "already a holiday", addHoliday("\"2026-01-09\""));
        assertError(400, "date is required", addHoliday("null"));
    }

    private String clockIn() throws Exception {
        return json(client.post(PERSON + "/clock-events", "{\"type\": \"IN\"}")).get("id").asText();
    }

    private HttpResponse<String> correct(String voidedIds, String added) throws Exception {
        return client.post(PERSON + "/corrections",
                "{\"voidedEventIds\": [" + voidedIds + "], \"addedEvents\": " + added + ", " + SIGNED);
    }

    private HttpResponse<String> justify(String type) throws Exception {
        return client.post(PERSON + "/justifications",
                "{\"type\": \"" + type + "\", \"slotStart\": \"2026-01-09T08:00\", " + SIGNED);
    }

    private HttpResponse<String> addHoliday(String date) throws Exception {
        return client.post("/api/holidays", "{\"date\": " + date + ", \"name\": \"Fiesta local\"}");
    }

    private JsonNode attendance() throws Exception {
        return json(client.get(PERSON + "/attendance?date=2026-01-09"));
    }
}
