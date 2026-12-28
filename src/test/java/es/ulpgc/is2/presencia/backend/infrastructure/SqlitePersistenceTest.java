package es.ulpgc.is2.presencia.backend.infrastructure;

import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.ClockOrigin;
import es.ulpgc.is2.presencia.backend.domain.ClockType;
import es.ulpgc.is2.presencia.backend.domain.Person;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.PersistenceException;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteClockEventRepository;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqliteDatabase;
import es.ulpgc.is2.presencia.backend.infrastructure.persistence.SqlitePersonRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SqlitePersistenceTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);
    private static final Person PERSON = new Person("P001", "Persona Uno", "Equipo A");
    private static final ClockEvent ENTRY = event("F1", "P001", EIGHT, ClockType.IN);
    private static final ClockEvent EXIT = event("F2", "P001", EIGHT.plusSeconds(30), ClockType.OUT);

    @TempDir
    Path folder;

    private SqlitePersonRepository people;
    private SqliteClockEventRepository events;

    @BeforeEach
    void openDatabase() {
        SqliteDatabase database = new SqliteDatabase(folder.resolve("data").resolve("presencia.db"));
        people = new SqlitePersonRepository(database);
        events = new SqliteClockEventRepository(database);
    }

    @Test
    void keepsPeopleAndEventsAfterARestart() {
        people.save(PERSON);
        events.save(ENTRY);
        events.save(EXIT);

        openDatabase();

        assertEquals(Optional.of(PERSON), people.findById("P001"));
        assertEquals(List.of(ENTRY, EXIT), events.findLogOf("P001").events());
    }

    @Test
    void returnsNothingForAnUnknownPerson() {
        assertTrue(people.findById("P999").isEmpty());
        assertTrue(events.findLogOf("P999").events().isEmpty());
    }

    @Test
    void updatesAPersonWithoutLosingTheirEvents() {
        Person moved = new Person("P001", "Persona Uno", "Equipo B");
        people.save(PERSON);
        events.save(ENTRY);

        people.save(moved);

        assertEquals(Optional.of(moved), people.findById("P001"));
        assertEquals(List.of(ENTRY), events.findLogOf("P001").events());
    }

    @Test
    void separatesTheEventsOfEachPerson() {
        ClockEvent otherEntry = event("F3", "P002", EIGHT, ClockType.IN);
        people.save(PERSON);
        people.save(new Person("P002", "Persona Dos", "Equipo A"));
        events.save(ENTRY);
        events.save(otherEntry);

        assertEquals(List.of(otherEntry), events.findLogOf("P002").events());
    }

    @Test
    void neverOverwritesARecordedEvent() {
        people.save(PERSON);
        events.save(ENTRY);

        assertThrows(PersistenceException.class, () -> events.save(event("F1", "P001", EIGHT.plusHours(1), ClockType.IN)));
        assertEquals(List.of(ENTRY), events.findLogOf("P001").events());
    }

    @Test
    void rejectsAnEventOfAPersonThatIsNotStored() {
        assertThrows(PersistenceException.class, () -> events.save(ENTRY));
    }

    private static ClockEvent event(String id, String personId, LocalDateTime timestamp, ClockType type) {
        return new ClockEvent(id, personId, timestamp, type, ClockOrigin.CLOCK_APP);
    }
}
