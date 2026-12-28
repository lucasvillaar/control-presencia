package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HolidayCalendarTest {
    private static final LocalDate EPIPHANY = LocalDate.of(2026, 1, 6);
    private static final HolidayCalendar CALENDAR = new HolidayCalendar(List.of(new Holiday(EPIPHANY, "Reyes")));
    private static final WorkingDays WEEKDAYS = new WorkingDays(EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));
    private static final TimeSlot MORNING = slot("08:00", "14:00");
    private static final TimeSlot AFTERNOON = slot("17:00", "20:00");
    private static final TimeSlot FULL_DAY = slot("08:00", "08:00");

    private static final Schedule OFFICE = new ContinuousSchedule("H1", "Oficina", WEEKDAYS, MORNING);
    private static final Schedule SHOP = new SplitSchedule("H2", "Tienda", WEEKDAYS, List.of(MORNING, AFTERNOON));
    private static final Schedule HOSPITAL =
            new RotatingShiftSchedule("H3", "Hospital", EPIPHANY, List.of(Shift.working("Mañana", MORNING)));
    private static final Schedule GUARDS = new GuardSchedule("H4", "Guardias", List.of(new Guard(EPIPHANY, FULL_DAY)));

    @Test
    void officeAndShopSchedulesAreOffOnHolidays() {
        assertTrue(CALENDAR.applyTo(OFFICE).slotsOn(EPIPHANY).isEmpty());
        assertTrue(CALENDAR.applyTo(SHOP).slotsOn(EPIPHANY).isEmpty());
    }

    @Test
    void theOtherDaysAreNotAffected() {
        LocalDate nextDay = EPIPHANY.plusDays(1);

        assertEquals(List.of(MORNING), CALENDAR.applyTo(OFFICE).slotsOn(nextDay));
        assertEquals(List.of(MORNING, AFTERNOON), CALENDAR.applyTo(SHOP).slotsOn(nextDay));
    }

    @Test
    void shiftsAndGuardsAreCoveredOnHolidays() {
        assertEquals(List.of(MORNING), CALENDAR.applyTo(HOSPITAL).slotsOn(EPIPHANY));
        assertEquals(List.of(FULL_DAY), CALENDAR.applyTo(GUARDS).slotsOn(EPIPHANY));
    }

    @Test
    void aHolidayIsNotAnAbsence() {
        DailyAttendance day = new AttendanceEvaluator(Duration.ZERO).evaluate(
                CALENDAR.applyTo(OFFICE), ClockLog.emptyFor("P001"), EPIPHANY, EPIPHANY.plusDays(1).atStartOfDay());

        assertEquals(AttendanceStatus.DAY_OFF, day.status());
    }

    @Test
    void keepsTheIdentityOfTheSchedule() {
        Schedule adapted = CALENDAR.applyTo(OFFICE);

        assertEquals("H1", adapted.id());
        assertEquals("Oficina", adapted.name());
    }

    @Test
    void rejectsIncompleteHolidays() {
        assertThrows(DomainException.class, () -> new Holiday(null, "Reyes"));
        assertThrows(DomainException.class, () -> new Holiday(EPIPHANY, " "));
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
