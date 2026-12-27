package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContinuousScheduleTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);
    private static final WorkingDays WEEKDAYS =
            new WorkingDays(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
    private static final TimeSlot MORNING = new TimeSlot(LocalTime.of(8, 0), LocalTime.of(15, 0));

    @Test
    void hasASingleSlotOnWorkingDays() {
        Schedule office = office();

        assertEquals(List.of(MORNING), office.slotsOn(FRIDAY));
        assertEquals(List.of(MORNING), office.slotsOn(FRIDAY.plusDays(3)));
    }

    @Test
    void hasNoSlotsOnDaysOff() {
        Schedule office = office();

        assertTrue(office.slotsOn(FRIDAY.plusDays(1)).isEmpty());
        assertTrue(office.slotsOn(FRIDAY.plusDays(2)).isEmpty());
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, () -> new ContinuousSchedule(" ", "Oficina", WEEKDAYS, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", null, WEEKDAYS, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", "Oficina", null, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", "Oficina", WEEKDAYS, null));
    }

    private static Schedule office() {
        return new ContinuousSchedule("H1", "Oficina", WEEKDAYS, MORNING);
    }
}
