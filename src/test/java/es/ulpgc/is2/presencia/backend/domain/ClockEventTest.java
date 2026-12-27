package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ClockEventTest {
    private static final LocalDateTime EIGHT = LocalDateTime.of(2026, 1, 9, 8, 0);

    @Test
    void distinguishesEntriesFromExits() {
        assertTrue(event(EIGHT, ClockType.IN).isEntry());
        assertFalse(event(EIGHT, ClockType.OUT).isEntry());
    }

    @Test
    void keepsTheTimeWithSecondPrecision() {
        ClockEvent event = event(EIGHT.plusSeconds(12).plusNanos(345), ClockType.IN);

        assertEquals(EIGHT.plusSeconds(12), event.timestamp());
    }

    @Test
    void rejectsIncompleteData() {
        ClockOrigin app = ClockOrigin.CLOCK_APP;

        assertThrows(DomainException.class, () -> new ClockEvent(" ", "P001", EIGHT, ClockType.IN, app));
        assertThrows(DomainException.class, () -> new ClockEvent("F1", null, EIGHT, ClockType.IN, app));
        assertThrows(DomainException.class, () -> new ClockEvent("F1", "P001", null, ClockType.IN, app));
        assertThrows(DomainException.class, () -> new ClockEvent("F1", "P001", EIGHT, null, app));
        assertThrows(DomainException.class, () -> new ClockEvent("F1", "P001", EIGHT, ClockType.IN, null));
    }

    private static ClockEvent event(LocalDateTime timestamp, ClockType type) {
        return new ClockEvent("F1", "P001", timestamp, type, ClockOrigin.CLOCK_APP);
    }
}
