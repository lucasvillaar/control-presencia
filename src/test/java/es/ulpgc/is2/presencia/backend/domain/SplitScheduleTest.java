package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SplitScheduleTest {
    private static final LocalDate SATURDAY = LocalDate.of(2026, 1, 10);
    private static final Set<DayOfWeek> OPENING_DAYS = EnumSet.range(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY);
    private static final TimeSlot MORNING = slot("10:00", "14:00");
    private static final TimeSlot AFTERNOON = slot("17:00", "21:00");

    @Test
    void hasMorningAndAfternoonSlotsOnWorkingDays() {
        assertEquals(List.of(MORNING, AFTERNOON), split(MORNING, AFTERNOON).slotsOn(SATURDAY));
    }

    @Test
    void hasNoSlotsOnDaysOff() {
        assertTrue(split(MORNING, AFTERNOON).slotsOn(SATURDAY.plusDays(1)).isEmpty());
    }

    @Test
    void allowsTheLastSlotToCrossMidnight() {
        TimeSlot dinner = slot("20:00", "00:30");

        assertEquals(List.of(MORNING, dinner), split(MORNING, dinner).slotsOn(SATURDAY));
    }

    @Test
    void rejectsSlotsWithoutABreakBetweenThem() {
        assertThrows(DomainException.class, () -> split(MORNING, slot("13:00", "18:00")));
        assertThrows(DomainException.class, () -> split(MORNING, slot("14:00", "18:00")));
    }

    @Test
    void rejectsSlotsOutOfOrder() {
        assertThrows(DomainException.class, () -> split(AFTERNOON, MORNING));
        assertThrows(DomainException.class, () -> split(slot("20:00", "00:30"), slot("21:00", "22:00")));
    }

    @Test
    void rejectsALastSlotThatReachesTheNextWorkingDay() {
        assertThrows(DomainException.class, () -> split(MORNING, slot("20:00", "11:00")));
    }

    @Test
    void rejectsIncompleteData() {
        assertThrows(DomainException.class, () -> split(MORNING));
        assertThrows(DomainException.class, () -> new SplitSchedule("H2", "Restaurante", OPENING_DAYS, null));
        assertThrows(DomainException.class,
                () -> new SplitSchedule("H2", "Restaurante", Set.of(), List.of(MORNING, AFTERNOON)));
    }

    private static Schedule split(TimeSlot... slots) {
        return new SplitSchedule("H2", "Restaurante", OPENING_DAYS, List.of(slots));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
