package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClockCorrectionTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);
    private static final LocalDateTime NEXT_DAY = EIGHT.plusDays(1);
    private static final ClockEvent ENTRY = clocked("F1", EIGHT, ClockType.IN);
    private static final ClockEvent EXIT = clocked("F2", EIGHT.plusHours(7), ClockType.OUT);
    private static final ClockEvent NEXT_ENTRY = clocked("F3", NEXT_DAY, ClockType.IN);
    private static final ClockLog LOG = ClockLog.emptyFor("P001").with(ENTRY).with(EXIT).with(NEXT_ENTRY);

    @Test
    void replacesAnEventRecordedAtTheWrongTime() {
        ClockEvent rightEntry = manual("F4", EIGHT.minusMinutes(30), ClockType.IN);

        ClockLog corrected = LOG.correctedWith(correction(List.of(ENTRY), List.of(rightEntry)));

        assertEquals(List.of(rightEntry, EXIT, NEXT_ENTRY), corrected.events());
        assertEquals(List.of(ENTRY, EXIT, NEXT_ENTRY), LOG.events());
    }

    @Test
    void addsAWholeSessionBetweenOthers() {
        ClockEvent entry = manual("F4", EIGHT.plusHours(8), ClockType.IN);
        ClockEvent exit = manual("F5", EIGHT.plusHours(10), ClockType.OUT);

        ClockLog corrected = LOG.correctedWith(correction(List.of(), List.of(exit, entry)));

        assertEquals(List.of(ENTRY, EXIT, entry, exit, NEXT_ENTRY), corrected.events());
    }

    @Test
    void voidsAWholeSession() {
        ClockLog corrected = LOG.correctedWith(correction(List.of(ENTRY, EXIT), List.of()));

        assertEquals(List.of(NEXT_ENTRY), corrected.events());
    }

    @Test
    void rejectsACorrectionThatLeavesTheLogIncoherent() {
        assertIncoherent(correction(List.of(ENTRY), List.of()));
        assertIncoherent(correction(List.of(), List.of(manual("F4", EIGHT.plusHours(8), ClockType.IN))));
    }

    @Test
    void rejectsVoidingAnEventThatIsNotInTheLog() {
        assertIncoherent(correction(List.of(clocked("F9", EIGHT, ClockType.IN)), List.of()));
    }

    @Test
    void requiresAReasonAnAuthorAndSomeChange() {
        assertThrows(DomainException.class, () -> correction(List.of(), List.of()));
        assertThrows(DomainException.class, () -> new ClockCorrection(
                "C1", "P001", List.of(ENTRY), List.of(), " ", "Persona Responsable", NEXT_DAY));
        assertThrows(DomainException.class, () -> new ClockCorrection(
                "C1", "P001", List.of(ENTRY), List.of(), "Olvido", null, NEXT_DAY));
    }

    @Test
    void rejectsAddedEventsThatAreInTheFutureOrNotMarkedAsManual() {
        ClockEvent future = manual("F4", NEXT_DAY.plusHours(5), ClockType.OUT);
        ClockEvent unmarked = clocked("F5", NEXT_DAY.plusHours(1), ClockType.OUT);

        assertThrows(DomainException.class, () -> correction(List.of(), List.of(future)));
        assertThrows(DomainException.class, () -> correction(List.of(), List.of(unmarked)));
    }

    private static void assertIncoherent(ClockCorrection correction) {
        assertThrows(IncoherentClockEventException.class, () -> LOG.correctedWith(correction));
    }

    private static ClockCorrection correction(List<ClockEvent> voided, List<ClockEvent> added) {
        return new ClockCorrection("C1", "P001", voided, added, "Olvido", "Persona Responsable", NEXT_DAY.plusHours(2));
    }

    private static ClockEvent clocked(String id, LocalDateTime timestamp, ClockType type) {
        return new ClockEvent(id, "P001", timestamp, type, ClockOrigin.CLOCK_APP);
    }

    private static ClockEvent manual(String id, LocalDateTime timestamp, ClockType type) {
        return new ClockEvent(id, "P001", timestamp, type, ClockOrigin.MANUAL_CORRECTION);
    }
}
