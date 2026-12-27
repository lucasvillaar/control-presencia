package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ContinuousScheduleTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);
    private static final Set<DayOfWeek> WEEKDAYS = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY);
    private static final TimeSlot MORNING = new TimeSlot(LocalTime.of(8, 0), LocalTime.of(15, 0));

    @Test
    void hasASingleSlotOnWorkingDays() {
        Schedule office = office(WEEKDAYS);

        assertEquals(List.of(MORNING), office.slotsOn(FRIDAY));
        assertEquals(List.of(MORNING), office.slotsOn(FRIDAY.plusDays(3)));
    }

    @Test
    void hasNoSlotsOnDaysOff() {
        Schedule office = office(WEEKDAYS);

        assertTrue(office.slotsOn(FRIDAY.plusDays(1)).isEmpty());
        assertTrue(office.slotsOn(FRIDAY.plusDays(2)).isEmpty());
    }

    @Test
    void isNotAffectedByLaterChangesToTheGivenDays() {
        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.FRIDAY);
        Schedule office = office(days);

        days.clear();

        assertEquals(List.of(MORNING), office.slotsOn(FRIDAY));
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, () -> new ContinuousSchedule(" ", "Oficina", WEEKDAYS, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", null, WEEKDAYS, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", "Oficina", null, MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", "Oficina", Set.of(), MORNING));
        assertThrows(DomainException.class, () -> new ContinuousSchedule("H1", "Oficina", WEEKDAYS, null));
    }

    private static Schedule office(Set<DayOfWeek> days) {
        return new ContinuousSchedule("H1", "Oficina", days, MORNING);
    }
}
