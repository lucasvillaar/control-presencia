package es.ulpgc.is2.presencia.backend.application;

import es.ulpgc.is2.presencia.backend.application.dto.ClockCorrectionDto;
import es.ulpgc.is2.presencia.backend.application.dto.ClockEventDto;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest;
import es.ulpgc.is2.presencia.backend.application.dto.CorrectionRequest.NewEvent;
import es.ulpgc.is2.presencia.backend.application.service.ClockingService;
import es.ulpgc.is2.presencia.backend.application.service.PersonNotFoundException;
import es.ulpgc.is2.presencia.backend.domain.ClockType;
import es.ulpgc.is2.presencia.backend.domain.IncoherentClockEventException;
import es.ulpgc.is2.presencia.backend.domain.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClockCorrectionServiceTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);

    private final FakePersonRepository people = new FakePersonRepository();
    private final FakeClockStorage storage = new FakeClockStorage();
    private final AdjustableClock clock = new AdjustableClock(EIGHT);
    private final ClockingService service = new ClockingService(people, storage, storage, clock);

    @BeforeEach
    void setUp() {
        people.save(new Person("P001", "Persona Uno", "Equipo A"));
        people.save(new Person("P002", "Persona Dos", "Equipo A"));
    }

    @Test
    void aForgottenExitStopsBlockingTheNextEntryOnceCorrected() {
        service.clockIn("P001");
        clock.moveTo(EIGHT.plusDays(1));
        assertThrows(IncoherentClockEventException.class, () -> service.clockIn("P001"));

        service.correct(request("P001", List.of(), new NewEvent(ClockType.OUT, EIGHT.plusHours(7))));

        assertDoesNotThrow(() -> service.clockIn("P001"));
        assertEquals(3, storage.findLogOf("P001").events().size());
    }

    @Test
    void remembersTheVoidedEventWithTheReasonAuthorAndDate() {
        ClockEventDto entry = service.clockIn("P001");
        clock.moveTo(EIGHT.plusHours(1));

        service.correct(request("P001", List.of(entry.id(), entry.id()), new NewEvent(ClockType.IN, EIGHT.minusMinutes(10))));

        ClockCorrectionDto correction = service.correctionsOf("P001").getFirst();
        assertEquals(List.of(entry), correction.voided());
        assertEquals("MANUAL_CORRECTION", correction.added().getFirst().origin());
        assertEquals("Olvido", correction.reason());
        assertEquals("Persona Responsable", correction.author());
        assertEquals("2026-01-09T09:00", correction.recordedAt());
    }

    @Test
    void doesNotSaveARejectedCorrection() {
        ClockEventDto entry = service.clockIn("P001");
        clock.moveTo(EIGHT.plusHours(1));

        assertThrows(IncoherentClockEventException.class, () -> service.correct(
                request("P001", List.of(), new NewEvent(ClockType.IN, EIGHT.plusMinutes(5)))));

        assertTrue(service.correctionsOf("P001").isEmpty());
        assertEquals(entry.id(), storage.findLogOf("P001").events().getFirst().id());
    }

    @Test
    void rejectsVoidingTheEventOfAnotherPersonOrTheSameEventTwice() {
        ClockEventDto entry = service.clockIn("P001");

        assertThrows(IncoherentClockEventException.class, () -> service.correct(request("P002", List.of(entry.id()))));

        service.correct(request("P001", List.of(entry.id())));
        assertThrows(IncoherentClockEventException.class, () -> service.correct(request("P001", List.of(entry.id()))));
    }

    @Test
    void rejectsAnUnknownPerson() {
        assertThrows(PersonNotFoundException.class, () -> service.correct(request("P999", List.of("F1"))));
        assertThrows(PersonNotFoundException.class, () -> service.correctionsOf("P999"));
    }

    private static CorrectionRequest request(String personId, List<String> voided, NewEvent... added) {
        return new CorrectionRequest(personId, voided, List.of(added), "Olvido", "Persona Responsable");
    }
}
