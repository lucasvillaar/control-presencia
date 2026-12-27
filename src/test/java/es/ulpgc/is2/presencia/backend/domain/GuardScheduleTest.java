package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GuardScheduleTest {
    private static final LocalDate SATURDAY = LocalDate.of(2026, 1, 10);
    private static final TimeSlot FULL_DAY = slot("08:00", "08:00");

    @Test
    void hasSlotsOnlyOnGuardDates() {
        Schedule guards = guards(new Guard(SATURDAY, FULL_DAY));

        assertEquals(List.of(FULL_DAY), guards.slotsOn(SATURDAY));
        assertTrue(guards.slotsOn(SATURDAY.plusDays(1)).isEmpty());
        assertTrue(guards.slotsOn(SATURDAY.plusWeeks(1)).isEmpty());
    }

    @Test
    void ordersTheGuardsOfTheSameDay() {
        TimeSlot morning = slot("08:00", "14:00");
        TimeSlot night = slot("20:00", "08:00");

        Schedule guards = guards(new Guard(SATURDAY, night), new Guard(SATURDAY, morning));

        assertEquals(List.of(morning, night), guards.slotsOn(SATURDAY));
    }

    @Test
    void allowsAGuardToStartWhenThePreviousOneEnds() {
        assertDoesNotThrow(() -> guards(new Guard(SATURDAY, FULL_DAY), new Guard(SATURDAY.plusDays(1), FULL_DAY)));
    }

    @Test
    void rejectsOverlappingGuards() {
        Guard fullDay = new Guard(SATURDAY, FULL_DAY);

        assertThrows(DomainException.class, () -> guards(fullDay, fullDay));
        assertThrows(DomainException.class, () -> guards(fullDay, new Guard(SATURDAY, slot("20:00", "22:00"))));
        assertThrows(DomainException.class, () -> guards(new Guard(SATURDAY.plusDays(1), slot("07:00", "15:00")), fullDay));
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, GuardScheduleTest::guards);
        assertThrows(DomainException.class, () -> new GuardSchedule("H4", "Guardias", null));
        assertThrows(DomainException.class, () -> new Guard(null, FULL_DAY));
        assertThrows(DomainException.class, () -> new Guard(SATURDAY, null));
    }

    private static Schedule guards(Guard... guards) {
        return new GuardSchedule("H4", "Guardias", List.of(guards));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
