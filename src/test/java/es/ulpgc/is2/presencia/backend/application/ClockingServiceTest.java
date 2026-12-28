package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.port.out.PersonRepository;
import es.ulpgc.is2.presencia.backend.application.service.ClockingService;
import es.ulpgc.is2.presencia.backend.application.service.PersonNotFoundException;
import es.ulpgc.is2.presencia.backend.domain.ClockEvent;
import es.ulpgc.is2.presencia.backend.domain.IncoherentClockEventException;
import es.ulpgc.is2.presencia.backend.domain.Person;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ClockingServiceTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);
    private static final Map<String, Person> PEOPLE = Map.of(
            "P001", new Person("P001", "Persona Uno", "Equipo A"),
            "P002", new Person("P002", "Persona Dos", "Equipo A"));

    private final PersonRepository people = id -> Optional.ofNullable(PEOPLE.get(id));
    private final FakeClockEventRepository events = new FakeClockEventRepository();
    private final AdjustableClock clock = new AdjustableClock(EIGHT);
    private final ClockingService service = new ClockingService(people, events, clock);

    @Test
    void recordsTheEntryAndTheExitAtTheCurrentTime() {
        ClockEventDto entry = service.clockIn("P001");
        clock.moveTo(EIGHT.plusHours(7));
        ClockEventDto exit = service.clockOut("P001");

        assertEquals("IN", entry.type());
        assertEquals("2026-01-09T08:00", entry.timestamp());
        assertEquals("OUT", exit.type());
        assertEquals("2026-01-09T15:00", exit.timestamp());
        assertEquals("CLOCK_APP", exit.origin());
        assertEquals(List.of(entry.id(), exit.id()), savedIdsOf("P001"));
    }

    @Test
    void doesNotSaveARejectedEvent() {
        assertThrows(IncoherentClockEventException.class, () -> service.clockOut("P001"));
        assertTrue(savedIdsOf("P001").isEmpty());

        ClockEventDto entry = service.clockIn("P001");
        clock.moveTo(EIGHT.plusMinutes(1));

        assertThrows(IncoherentClockEventException.class, () -> service.clockIn("P001"));
        assertEquals(List.of(entry.id()), savedIdsOf("P001"));
    }

    @Test
    void keepsThePeopleIndependent() {
        service.clockIn("P001");

        assertThrows(IncoherentClockEventException.class, () -> service.clockOut("P002"));
        assertDoesNotThrow(() -> service.clockIn("P002"));
    }

    @Test
    void rejectsAnUnknownPerson() {
        assertThrows(PersonNotFoundException.class, () -> service.clockIn("P999"));
        assertTrue(savedIdsOf("P999").isEmpty());
    }

    @Test
    void recordsASingleEntryWhenSeveralRequestsArriveAtOnce() {
        AtomicInteger recorded = new AtomicInteger();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 50; i++) {
                executor.submit(() -> {
                    service.clockIn("P001");
                    recorded.incrementAndGet();
                });
            }
        }

        assertEquals(1, recorded.get());
        assertEquals(1, savedIdsOf("P001").size());
    }

    private List<String> savedIdsOf(String personId) {
        return events.findLogOf(personId).events().stream().map(ClockEvent::id).toList();
    }
}
