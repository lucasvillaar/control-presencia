package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClockLogTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);
    private static final ClockEvent ENTRY = event("P001", EIGHT, ClockType.IN);
    private static final ClockEvent EXIT = event("P001", EIGHT.plusHours(7), ClockType.OUT);
    private static final ClockLog EMPTY = ClockLog.emptyFor("P001");

    @Test
    void knowsWhetherThePersonIsInside() {
        assertFalse(EMPTY.isInside());
        assertTrue(EMPTY.with(ENTRY).isInside());
        assertFalse(EMPTY.with(ENTRY).with(EXIT).isInside());
    }

    @Test
    void addingAnEventDoesNotChangeTheOriginalLog() {
        ClockLog entered = EMPTY.with(ENTRY);

        entered.with(EXIT);

        assertEquals(List.of(ENTRY), entered.events());
        assertTrue(EMPTY.events().isEmpty());
    }

    @Test
    void rejectsADuplicatedEntry() {
        ClockLog entered = EMPTY.with(ENTRY);

        assertIncoherent(entered, event("P001", EIGHT.plusMinutes(1), ClockType.IN));
    }

    @Test
    void rejectsAnExitWithoutAPreviousEntry() {
        assertIncoherent(EMPTY, EXIT);
        assertIncoherent(EMPTY.with(ENTRY).with(EXIT), event("P001", EIGHT.plusHours(8), ClockType.OUT));
    }

    @Test
    void rejectsAnEventThatIsNotLaterThanTheLastOne() {
        ClockLog entered = EMPTY.with(ENTRY);

        assertIncoherent(entered, event("P001", EIGHT.minusMinutes(1), ClockType.OUT));
        assertIncoherent(entered, event("P001", EIGHT, ClockType.OUT));
    }

    @Test
    void rejectsEventsOfAnotherPerson() {
        assertIncoherent(EMPTY, event("P002", EIGHT, ClockType.IN));
    }

    @Test
    void acceptsAManualCorrectionOfAForgottenExit() {
        ClockEvent forgottenExit = new ClockEvent("F2", "P001", EXIT.timestamp(), ClockType.OUT, ClockOrigin.MANUAL_CORRECTION);
        ClockEvent nextDayEntry = event("P001", EIGHT.plusDays(1), ClockType.IN);

        assertIncoherent(EMPTY.with(ENTRY), nextDayEntry);
        assertTrue(EMPTY.with(ENTRY).with(forgottenExit).with(nextDayEntry).isInside());
    }

    private static void assertIncoherent(ClockLog log, ClockEvent event) {
        assertThrows(IncoherentClockEventException.class, () -> log.with(event));
    }

    private static ClockEvent event(String personId, LocalDateTime timestamp, ClockType type) {
        return new ClockEvent("F1", personId, timestamp, type, ClockOrigin.CLOCK_APP);
    }
}
