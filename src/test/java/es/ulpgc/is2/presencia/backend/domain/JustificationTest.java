package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static es.ulpgc.is2.presencia.backend.domain.IncidentType.*;
import static org.junit.jupiter.api.Assertions.*;

class JustificationTest {
    private static final LocalDateTime SLOT = LocalDateTime.of(2026, 1, 9, 8, 0);
    private static final LocalDateTime NOON = SLOT.withHour(12);
    private static final Incident LATE = new Incident(LATE_ARRIVAL, SLOT, Duration.ofMinutes(20));

    @Test
    void aJustifiedIncidentKeepsTheOriginalData() {
        Justification medical = justification("J1", "P001", LATE_ARRIVAL, SLOT, NOON);

        ReviewedIncident reviewed = ReviewedIncident.of("P001", LATE, List.of(medical));

        assertTrue(reviewed.isJustified());
        assertEquals(LATE, reviewed.incident());
        assertEquals("Cita médica", reviewed.justifications().getFirst().reason());
        assertEquals("Responsable Uno", reviewed.justifications().getFirst().author());
    }

    @Test
    void ignoresJustificationsOfOtherIncidents() {
        List<Justification> others = List.of(
                justification("J1", "P002", LATE_ARRIVAL, SLOT, NOON),
                justification("J2", "P001", EARLY_DEPARTURE, SLOT, NOON),
                justification("J3", "P001", LATE_ARRIVAL, SLOT.plusDays(1), NOON));

        assertFalse(ReviewedIncident.of("P001", LATE, others).isJustified());
    }

    @Test
    void keepsEveryJustificationInOrder() {
        Justification first = justification("J1", "P001", LATE_ARRIVAL, SLOT, NOON);
        Justification second = justification("J2", "P001", LATE_ARRIVAL, SLOT, NOON.plusHours(1));

        assertEquals(List.of(first, second),
                ReviewedIncident.of("P001", LATE, List.of(second, first)).justifications());
    }

    @Test
    void requiresAReasonAndAnAuthor() {
        assertThrows(DomainException.class,
                () -> new Justification("J1", "P001", LATE_ARRIVAL, SLOT, " ", "Responsable Uno", NOON));
        assertThrows(DomainException.class,
                () -> new Justification("J1", "P001", LATE_ARRIVAL, SLOT, "Cita médica", null, NOON));
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, () -> justification(" ", "P001", LATE_ARRIVAL, SLOT, NOON));
        assertThrows(DomainException.class, () -> justification("J1", null, LATE_ARRIVAL, SLOT, NOON));
        assertThrows(DomainException.class, () -> justification("J1", "P001", null, SLOT, NOON));
        assertThrows(DomainException.class, () -> justification("J1", "P001", LATE_ARRIVAL, null, NOON));
        assertThrows(DomainException.class, () -> justification("J1", "P001", LATE_ARRIVAL, SLOT, null));
    }

    private static Justification justification(String id, String personId, IncidentType type,
                                               LocalDateTime slotStart, LocalDateTime recordedAt) {
        return new Justification(id, personId, type, slotStart, "Cita médica", "Responsable Uno", recordedAt);
    }
}
