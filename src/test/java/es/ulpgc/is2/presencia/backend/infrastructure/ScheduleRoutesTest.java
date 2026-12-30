package es.ulpgc.is2.presencia.backend.infrastructure;

import com.fasterxml.jackson.databind.JsonNode;
import es.ulpgc.is2.presencia.backend.BackendApplication;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.web.PresenceHttpServer;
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

import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.assertError;
import static es.ulpgc.is2.presencia.backend.infrastructure.HttpTestClient.json;
import static org.junit.jupiter.api.Assertions.*;

class ScheduleRoutesTest {
    private static final String OFFICE = """
            {"type": "CONTINUOUS", "name": "Oficina", "workingDays": ["MONDAY", "FRIDAY"],
             "slot": {"start": "08:00", "end": "15:00"}}""";
    private static final String SHOP = """
            {"type": "SPLIT", "name": "Tienda", "workingDays": ["SATURDAY"],
             "slots": [{"start": "09:00", "end": "13:00"}, {"start": "17:00", "end": "20:00"}]}""";
    private static final String HOSPITAL = """
            {"type": "ROTATING", "name": "Hospital", "referenceDate": "2026-01-09",
             "cycle": [{"name": "Noche", "slots": [{"start": "22:00", "end": "06:00"}]}, {"name": "Libre", "slots": []}]}""";
    private static final String ON_CALL = """
            {"type": "GUARD", "name": "Guardias",
             "guards": [{"date": "2026-01-09", "slot": {"start": "20:00", "end": "08:00"}}]}""";

    @TempDir
    Path folder;

    private PresenceHttpServer server;
    private HttpTestClient client;

    @BeforeEach
    void setUp() throws IOException {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("presencia.db"));
        new SqlitePersonRepository(database).save(new Person("P001", "Persona Uno", "Equipo A"));
        server = BackendApplication.createServer(database, Clock.fixed(Instant.parse("2026-01-09T07:00:00Z"), ZoneOffset.UTC));
        client = new HttpTestClient(server.start(0));
    }

    @AfterEach
    void tearDown() {
        server.stop();
    }

    @Test
    void createsEveryTypeOfScheduleAndUsesIt() throws Exception {
        assertEquals("[\"2026-01-09T08:00\",\"2026-01-09T15:00\"]", slotOnFridayWith(OFFICE));
        assertEquals("[\"2026-01-09T22:00\",\"2026-01-10T06:00\"]", slotOnFridayWith(HOSPITAL));
        assertEquals("[\"2026-01-09T20:00\",\"2026-01-10T08:00\"]", slotOnFridayWith(ON_CALL));
        assertEquals(201, client.post("/api/schedules", SHOP).statusCode());

        assertEquals(4, json(client.get("/api/schedules")).size());
    }

    @Test
    void explainsWhyAScheduleIsNotValid() throws Exception {
        assertError(400, "At least one working day", client.post("/api/schedules", OFFICE.replace("\"MONDAY\", \"FRIDAY\"", "")));
        assertError(400, "separated by a break", client.post("/api/schedules", SHOP.replace("17:00", "12:00")));
        assertError(400, "slot is required", client.post("/api/schedules", "{\"type\": \"CONTINUOUS\", \"name\": \"A\", \"workingDays\": [\"MONDAY\"]}"));
        assertError(400, "Malformed JSON", client.post("/api/schedules", OFFICE.replace("08:00", "8 de la tarde")));
        assertError(400, "Malformed JSON", client.post("/api/schedules", OFFICE.replace("CONTINUOUS", "OTHER")));
        assertError(400, "Malformed JSON", client.post("/api/schedules", SHOP.replace("[{", "[null, {")));
        assertEquals(0, json(client.get("/api/schedules")).size());
    }

    @Test
    void replacesAWrongAssignment() throws Exception {
        String schedule = create(OFFICE);
        String wrong = json(assign(schedule, "\"team\": \"Equipo A\"")).get("id").asText();
        assertError(409, "cancel it first", assign(schedule, "\"team\": \"Equipo A\""));

        HttpResponse<String> cancelled = cancel(wrong);
        assertEquals(201, cancelled.statusCode());
        assertEquals(201, assign(schedule, "\"team\": \"Equipo A\"").statusCode());

        JsonNode cancellations = json(client.get("/api/assignments/cancellations"));
        assertEquals(1, json(client.get("/api/assignments")).size());
        assertEquals(wrong, cancellations.get(0).get("assignment").get("id").asText());
        assertEquals("Error", cancellations.get(0).get("reason").asText());
        assertError(404, "Assignment not found", cancel(wrong));
    }

    @Test
    void rejectsAnAssignmentWithoutASingleKnownAssignee() throws Exception {
        String schedule = create(OFFICE);

        assertError(400, "Either a person or a team", assign(schedule, "\"team\": \"Equipo A\", \"personId\": \"P001\""));
        assertError(400, "Either a person or a team", assign(schedule, "\"team\": null"));
        assertError(404, "Person not found", assign(schedule, "\"personId\": \"P999\""));
        assertError(404, "Schedule not found", assign("H9", "\"personId\": \"P001\""));
    }

    /** Each schedule replaces the previous one, so the assignment in force is cancelled first. */
    private String slotOnFridayWith(String schedule) throws Exception {
        for (JsonNode assignment : json(client.get("/api/assignments"))) {
            cancel(assignment.get("id").asText());
        }
        assertEquals(201, assign(create(schedule), "\"personId\": \"P001\"").statusCode());
        JsonNode slot = json(client.get("/api/people/P001/attendance?date=2026-01-09")).get("slots").get(0);
        return "[" + slot.get("start") + "," + slot.get("end") + "]";
    }

    private String create(String schedule) throws Exception {
        return json(client.post("/api/schedules", schedule)).get("id").asText();
    }

    private HttpResponse<String> assign(String scheduleId, String assignee) throws Exception {
        return client.post("/api/assignments",
                "{\"scheduleId\": \"" + scheduleId + "\", " + assignee + ", \"start\": \"2026-01-01\"}");
    }

    private HttpResponse<String> cancel(String assignmentId) throws Exception {
        return client.post("/api/assignments/" + assignmentId + "/cancellation",
                "{\"reason\": \"Error\", \"author\": \"Persona Responsable\"}");
    }
}
