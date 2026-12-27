package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WorkingDaysTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);

    @Test
    void includesOnlyTheGivenDaysOfTheWeek() {
        WorkingDays workingDays = new WorkingDays(EnumSet.of(DayOfWeek.FRIDAY));

        assertTrue(workingDays.includes(FRIDAY));
        assertTrue(workingDays.includes(FRIDAY.plusWeeks(1)));
        assertFalse(workingDays.includes(FRIDAY.plusDays(1)));
    }

    @Test
    void isNotAffectedByLaterChangesToTheGivenDays() {
        Set<DayOfWeek> days = EnumSet.of(DayOfWeek.FRIDAY);
        WorkingDays workingDays = new WorkingDays(days);

        days.clear();

        assertTrue(workingDays.includes(FRIDAY));
    }

    @Test
    void rejectsMissingDays() {
        assertThrows(DomainException.class, () -> new WorkingDays(null));
        assertThrows(DomainException.class, () -> new WorkingDays(Set.of()));
    }
}
