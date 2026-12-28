package es.ulpgc.is2.presencia.backend.domain;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static es.ulpgc.is2.presencia.backend.domain.AttendanceStatus.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AttendanceStatusTest {
    private static final LocalDate FRIDAY = LocalDate.of(2026, 1, 9);
    private static final Schedule RESTAURANT = new SplitSchedule("H2", "Restaurante",
            new WorkingDays(Set.of(DayOfWeek.FRIDAY)), List.of(slot("10:00", "14:00"), slot("17:00", "21:00")));

    @Test
    void followsACorrectDay() {
        assertEquals(NOT_STARTED, statusAt("09:00"));
        assertEquals(PRESENT, statusAt("12:00", "10:00"));
        assertEquals(CLOCKED_OUT, statusAt("15:00", "10:00", "14:00"));
        assertEquals(PRESENT, statusAt("18:00", "10:00", "14:00", "17:00"));
        assertEquals(CLOCKED_OUT, statusAt("22:00", "10:00", "14:00", "17:00", "21:00"));
    }

    @Test
    void reportsLateArrivalsBeforeAndAfterClockingIn() {
        assertEquals(LATE, statusAt("10:30"));
        assertEquals(LATE, statusAt("12:00", "10:30"));
    }

    @Test
    void reportsAnEarlyDeparture() {
        assertEquals(EARLY_DEPARTURE, statusAt("15:00", "10:00", "13:00"));
    }

    @Test
    void distinguishesAFullAbsenceFromAPartialOne() {
        assertEquals(ABSENT, statusAt("22:00"));
        assertEquals(PARTIAL_ABSENCE, statusAt("22:00", "10:00", "14:00"));
    }

    @Test
    void aPendingExitPrevailsOverOtherIncidents() {
        assertEquals(PENDING_EXIT, statusAt("22:00", "10:30", "14:00", "17:00"));
    }

    @Test
    void reportsADayOffUnlessThePersonWorks() {
        LocalDate saturday = FRIDAY.plusDays(1);

        assertEquals(DAY_OFF, status(saturday, "12:00"));
        assertEquals(PRESENT, status(saturday, "12:00", "11:00"));
    }

    private static AttendanceStatus statusAt(String now, String... times) {
        return status(FRIDAY, now, times);
    }

    private static AttendanceStatus status(LocalDate date, String now, String... times) {
        ClockLog log = ClockLog.emptyFor("P001");
        for (int i = 0; i < times.length; i++) {
            ClockType type = i % 2 == 0 ? ClockType.IN : ClockType.OUT;
            log = log.with(new ClockEvent("F" + i, "P001", date.atTime(LocalTime.parse(times[i])), type, ClockOrigin.CLOCK_APP));
        }
        return new AttendanceEvaluator(Duration.ofMinutes(5))
                .evaluate(RESTAURANT, log, date, date.atTime(LocalTime.parse(now)))
                .status();
    }

    private static TimeSlot slot(String start, String end) {
        return new TimeSlot(LocalTime.parse(start), LocalTime.parse(end));
    }
}
